package com.agrismart.platform.farm.service;

import com.agrismart.platform.common.auth.AuthorizationRules;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.farm.dto.TaskAssignRequest;
import com.agrismart.platform.farm.dto.TaskCompleteRequest;
import com.agrismart.platform.farm.repository.FarmStaffRepository;
import com.agrismart.platform.farm.repository.FarmTaskRepository;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.farm.vo.StaffVO;
import com.agrismart.platform.farm.vo.TaskVO;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 农事工单业务服务。
 *
 * <p>对应生产农事模块工单派发与执行：分页查询、详情、派工/改派与完工打卡。
 * 农户角色仅能查询本人（手机号匹配员工档案）的工单；已完工工单不可改派或重复完工。</p>
 */
@Service
public class FarmTaskService {

  private static final Logger log = LoggerFactory.getLogger(FarmTaskService.class);

  private static final Set<String> STATUSES = Set.of("pending", "in_progress", "done");

  private final FarmTaskRepository taskRepository;
  private final FarmStaffRepository staffRepository;

  public FarmTaskService(FarmTaskRepository taskRepository, FarmStaffRepository staffRepository) {
    this.taskRepository = taskRepository;
    this.staffRepository = staffRepository;
  }

  /**
   * 工单列表。农户角色按登录用户映射的员工档案强制过滤。
   *
   * @param page         页码
   * @param size         每页条数
   * @param status       状态过滤，可为空
   * @param keyword      关键字，可为空
   * @param workerId     执行人过滤，可为空
   * @param farmerUserId 当前登录用户 id，农户角色时使用
   * @param role         当前登录角色
   * @return 分页结果
   */
  public PageVO<TaskVO> list(int page, int size, String status, String keyword, Long workerId,
      Long farmerUserId, String role) {
    String resolved = resolveStatus(status);
    Long effectiveWorker = workerId;
    if (AuthorizationRules.ROLE_FARMER.equals(role)) {
      Long staffId = farmerUserId == null ? null
          : staffRepository.findStaffIdByUserId(farmerUserId).orElse(null);
      if (staffId == null) {
        log.info("农户工单查询完成 userId={} 未匹配员工档案，返回空列表", farmerUserId);
        return new PageVO<>(0, page, size, List.of());
      }
      effectiveWorker = staffId;
    }
    long total = taskRepository.count(resolved, keyword, effectiveWorker);
    List<TaskVO> records = taskRepository.find(resolved, keyword, effectiveWorker,
        (page - 1) * size, size);
    log.info("农事工单列表查询完成 page={} size={} status={} keyword={} workerId={} role={} total={}",
        page, size, resolved, keyword, effectiveWorker, role, total);
    return new PageVO<>(total, page, size, records);
  }

  /**
   * 工单详情。
   *
   * @param id 工单 id
   * @return 工单记录
   */
  public TaskVO detail(long id) {
    return requireTask(id);
  }

  /**
   * 派工/改派。
   *
   * @param id      工单 id
   * @param request 派工请求
   * @return 派工后的工单
   */
  public TaskVO assign(long id, TaskAssignRequest request) {
    TaskVO task = requireTask(id);
    if ("done".equals(task.status())) {
      throw new BusinessException(ErrorCode.TASK_STATUS_INVALID, "已完成的工单不能改派");
    }
    StaffVO worker = staffRepository.findById(request.workerId())
        .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_FAILED, "执行人不存在"));
    if (!"active".equals(worker.status())) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "执行人已离职");
    }
    LocalDate planDate = request.planDate() != null ? request.planDate()
        : LocalDate.parse(task.planDate());
    String remark = request.remark() != null ? request.remark().trim() : task.remark();

    taskRepository.assign(id, request.workerId(), planDate, remark);
    log.info("农事工单派工完成 id={} code={} workerId={} worker={}", id, task.code(),
        request.workerId(), worker.name());
    return requireTask(id);
  }

  /**
   * 完工打卡。
   *
   * @param id      工单 id
   * @param request 完工请求
   * @return 完工后的工单
   */
  public TaskVO complete(long id, TaskCompleteRequest request) {
    TaskVO task = requireTask(id);
    if ("done".equals(task.status())) {
      throw new BusinessException(ErrorCode.TASK_STATUS_INVALID, "工单已完成，请勿重复提交");
    }
    LocalDate actualDate = request.actualDate() != null ? request.actualDate() : LocalDate.now();
    LocalDateTime clockinTime = parseClockin(request.clockinTime());
    String remark = request.remark() != null ? request.remark().trim() : task.remark();

    taskRepository.complete(id, actualDate, clockinTime, remark);
    log.info("农事工单完工完成 id={} code={} actualDate={} clockinTime={}", id, task.code(),
        actualDate, clockinTime);
    return requireTask(id);
  }

  private TaskVO requireTask(long id) {
    return taskRepository.findById(id)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "农事工单不存在"));
  }

  private String resolveStatus(String status) {
    if (!StringUtils.hasText(status)) {
      return null;
    }
    String value = status.trim().toLowerCase(Locale.ROOT);
    if (!STATUSES.contains(value)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "工单状态仅支持 pending/in_progress/done");
    }
    return value;
  }

  private LocalDateTime parseClockin(String value) {
    if (!StringUtils.hasText(value)) {
      return LocalDateTime.now();
    }
    String text = value.trim();
    try {
      return LocalDateTime.parse(text, TimeFormats.DATE_TIME);
    } catch (DateTimeParseException ignored) {
      // 继续尝试分钟级格式
    }
    try {
      return LocalDateTime.parse(text, TimeFormats.MINUTE);
    } catch (DateTimeParseException exception) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "打卡时间格式应为 yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd HH:mm");
    }
  }
}
