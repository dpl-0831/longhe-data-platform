package com.agrismart.platform.iot.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.iot.dto.RepairAssignRequest;
import com.agrismart.platform.iot.dto.RepairCompleteRequest;
import com.agrismart.platform.iot.dto.RepairVerifyRequest;
import com.agrismart.platform.iot.repository.IotRepairRepository;
import com.agrismart.platform.iot.repository.IotRepairRepository.RepairRow;
import com.agrismart.platform.iot.repository.IotRepairRepository.UserRow;
import com.agrismart.platform.iot.vo.RepairAcceptVO;
import com.agrismart.platform.iot.vo.RepairAssignVO;
import com.agrismart.platform.iot.vo.RepairCompleteVO;
import com.agrismart.platform.iot.vo.RepairListVO;
import com.agrismart.platform.iot.vo.RepairVerifyVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 维修工单业务服务。
 *
 * <p>对应接口设计报告 5.12、5.24、5.25、5.26：工单分页查询、派单、接单、
 * 完工提交与验收。数据库状态 verifying 对外映射为 completed，done 映射为
 * verified；完工提交后返回“待验收”，验收通过返回 verified。</p>
 */
@Service
public class IotRepairService {

  private static final Logger log = LoggerFactory.getLogger(IotRepairService.class);

  private static final Map<String, String> API_TO_DB_STATUS = Map.of(
      "pending", "pending",
      "assigned", "assigned",
      "repairing", "repairing",
      "completed", "verifying",
      "verified", "done");

  private static final Map<String, String> DB_TO_API_STATUS = Map.of(
      "pending", "pending",
      "assigned", "assigned",
      "repairing", "repairing",
      "verifying", "completed",
      "done", "verified");

  private final IotRepairRepository repairRepository;
  private final ObjectMapper objectMapper;

  public IotRepairService(IotRepairRepository repairRepository, ObjectMapper objectMapper) {
    this.repairRepository = repairRepository;
    this.objectMapper = objectMapper;
  }

  /**
   * 维修工单列表。
   *
   * @param page    页码
   * @param size    每页条数
   * @param status  接口状态，可为空
   * @param keyword 工单号或设备名称关键字，可为空
   * @param level   紧急程度，可为空
   * @return 工单列表
   */
  public RepairListVO list(int page, int size, String status, String keyword, String level) {
    List<String> dbStatuses = resolveStatus(status);
    String dbLevel = resolveLevel(level);
    long total = repairRepository.count(dbStatuses, keyword, dbLevel);
    List<RepairListVO.Item> records = repairRepository
        .findPage(dbStatuses, keyword, dbLevel, (page - 1) * size, size)
        .stream()
        .map(this::toListItem)
        .toList();
    log.info("维修工单列表查询完成 page={} size={} status={} keyword={} level={} total={}",
        page, size, status, keyword, level, total);
    return new RepairListVO(total, page, size, records);
  }

  /**
   * 派单。
   *
   * @param id      工单 id
   * @param request 派单请求
   * @return 派单结果
   */
  public RepairAssignVO assign(long id, RepairAssignRequest request) {
    RepairRow order = requireOrder(id);
    if (!"pending".equals(order.status())) {
      throw new BusinessException(ErrorCode.TASK_STATUS_INVALID, "当前工单状态不允许派单");
    }
    UserRow assignee = repairRepository.findUserByNameOrUsername(request.assignee().trim())
        .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_FAILED,
            "维修人不存在或不是可登录账号"));
    LocalDateTime now = LocalDateTime.now();
    repairRepository.assign(id, assignee.id(), now);
    log.info("维修工单派单完成 id={} code={} assigneeId={} assignee={}",
        id, order.code(), assignee.id(), assignee.name());
    return new RepairAssignVO(id, order.code(), "assigned", assignee.name(),
        TimeFormats.dateTime(now));
  }

  /**
   * 接单，仅被派单人可操作。
   *
   * @param id     工单 id
   * @param userId 当前登录用户 id
   * @return 接单结果
   */
  public RepairAcceptVO accept(long id, Long userId) {
    RepairRow order = requireOrder(id);
    if (!"assigned".equals(order.status())) {
      throw new BusinessException(ErrorCode.TASK_STATUS_INVALID, "当前工单状态不允许接单");
    }
    if (userId == null || order.assigneeId() == null || !order.assigneeId().equals(userId)) {
      throw new BusinessException(ErrorCode.FORBIDDEN, "仅被派单人可接单");
    }
    LocalDateTime now = LocalDateTime.now();
    repairRepository.accept(id, now);
    log.info("维修工单接单完成 id={} code={} userId={}", id, order.code(), userId);
    return new RepairAcceptVO(id, "repairing", TimeFormats.dateTime(now));
  }

  /**
   * 提交完工，仅被派单人可操作。
   *
   * @param id      工单 id
   * @param request 完工请求
   * @param userId  当前登录用户 id
   * @return 完工结果
   */
  public RepairCompleteVO complete(long id, RepairCompleteRequest request, Long userId) {
    RepairRow order = requireOrder(id);
    if (!"repairing".equals(order.status())) {
      throw new BusinessException(ErrorCode.TASK_STATUS_INVALID, "当前工单状态不允许提交完工");
    }
    if (userId == null || order.assigneeId() == null || !order.assigneeId().equals(userId)) {
      throw new BusinessException(ErrorCode.FORBIDDEN, "仅被派单人可提交完工");
    }
    if (request.photos() == null || request.photos().isEmpty() || request.photos().size() > 3) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "完工照片须为1-3张");
    }
    String photosJson = toJson(request.photos());
    String partsJson = StringUtils.hasText(request.parts())
        ? toJson(List.of(request.parts().trim()))
        : null;

    LocalDateTime now = LocalDateTime.now();
    repairRepository.complete(id, request.faultReason().trim(), request.repairDesc().trim(),
        partsJson, request.hours(), photosJson, now);
    log.info("维修工单完工提交 id={} code={} userId={} photos={} hours={}",
        id, order.code(), userId, request.photos().size(), request.hours());
    return new RepairCompleteVO(id, "待验收", TimeFormats.dateTime(now));
  }

  /**
   * 验收。
   *
   * @param id      工单 id
   * @param request 验收请求
   * @param userId  当前登录用户 id
   * @return 验收结果
   */
  public RepairVerifyVO verify(long id, RepairVerifyRequest request, Long userId) {
    RepairRow order = requireOrder(id);
    if (!"verifying".equals(order.status())) {
      throw new BusinessException(ErrorCode.TASK_STATUS_INVALID, "当前工单状态不允许验收");
    }
    long verifyBy = userId == null ? 0L : userId;
    String verifyName = userId == null ? "系统"
        : repairRepository.findUserName(userId).orElse("系统");
    LocalDateTime now = LocalDateTime.now();
    boolean pass = "pass".equalsIgnoreCase(request.result());
    if (pass) {
      repairRepository.verifyPass(id, verifyBy, request.remark(), now);
    } else {
      repairRepository.verifyReject(id, verifyBy, request.remark(), now);
    }
    log.info("维修工单验收完成 id={} code={} result={} verifyBy={}",
        id, order.code(), request.result(), verifyBy);
    return new RepairVerifyVO(id, pass ? "verified" : "completed", verifyName,
        TimeFormats.dateTime(now));
  }

  private RepairListVO.Item toListItem(RepairRow row) {
    return new RepairListVO.Item(
        row.id(),
        row.code(),
        row.deviceCode(),
        row.deviceName(),
        row.faultDesc(),
        "urgent".equals(row.level()) ? "紧急" : "一般",
        DB_TO_API_STATUS.getOrDefault(row.status(), row.status()),
        nullToEmpty(row.reporterName()),
        TimeFormats.minute(row.createdAt()),
        row.assigneeName()
    );
  }

  private RepairRow requireOrder(long id) {
    return repairRepository.findById(id)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "维修工单不存在"));
  }

  private List<String> resolveStatus(String status) {
    if (!StringUtils.hasText(status)) {
      return List.of();
    }
    String value = status.trim().toLowerCase(Locale.ROOT);
    String dbStatus = API_TO_DB_STATUS.get(value);
    if (dbStatus == null) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "工单状态仅支持 pending/assigned/repairing/completed/verified");
    }
    return List.of(dbStatus);
  }

  private String resolveLevel(String level) {
    if (!StringUtils.hasText(level)) {
      return null;
    }
    String value = level.trim().toLowerCase(Locale.ROOT);
    return switch (value) {
      case "紧急", "urgent" -> "urgent";
      case "一般", "normal" -> "normal";
      default -> throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "紧急程度仅支持 一般/紧急");
    };
  }

  private String toJson(Object value) {
    try {
      return objectMapper.writeValueAsString(value);
    } catch (JsonProcessingException exception) {
      throw new BusinessException(ErrorCode.INTERNAL_ERROR, "数据序列化失败");
    }
  }

  private String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
