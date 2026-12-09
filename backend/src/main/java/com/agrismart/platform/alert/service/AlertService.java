package com.agrismart.platform.alert.service;

import com.agrismart.platform.alert.dto.AlertArchiveRequest;
import com.agrismart.platform.alert.dto.AlertAssignRequest;
import com.agrismart.platform.alert.dto.AlertHandleRequest;
import com.agrismart.platform.alert.repository.AlertRepository;
import com.agrismart.platform.alert.vo.AlertStatsVO;
import com.agrismart.platform.alert.vo.AlertStepVO;
import com.agrismart.platform.alert.vo.AlertVO;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.farm.vo.PageVO;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 告警记录业务服务。
 *
 * <p>对应告警消息中心：分页查询、详情（含处理时间线）、统计，以及认领、派单、
 * 处理、归档四种流转。已归档告警不可再流转，非法状态流转返回 40907。</p>
 */
@Service
public class AlertService {

  private static final Logger log = LoggerFactory.getLogger(AlertService.class);

  private static final Set<String> LEVELS = Set.of("info", "serious", "urgent");
  private static final Set<String> STATUSES =
      Set.of("unhandled", "dispatched", "processing", "archived");
  private static final String STATUS_ARCHIVED = "archived";

  private final AlertRepository alertRepository;

  public AlertService(AlertRepository alertRepository) {
    this.alertRepository = alertRepository;
  }

  /**
   * 告警分页列表。
   *
   * @param page      页码
   * @param size      每页条数
   * @param level     等级，可为空
   * @param status    状态，可为空
   * @param keyword   编号/标题/描述关键字，可为空
   * @param startDate 发生日期起，可为空
   * @param endDate   发生日期止，可为空
   * @return 分页结果
   */
  public PageVO<AlertVO> list(int page, int size, String level, String status, String keyword,
      LocalDate startDate, LocalDate endDate) {
    String resolvedLevel = resolveEnum(level, LEVELS, "告警等级");
    String resolvedStatus = resolveEnum(status, STATUSES, "告警状态");
    long total = alertRepository.count(resolvedLevel, resolvedStatus, keyword, startDate, endDate);
    List<AlertVO> records = alertRepository.find(resolvedLevel, resolvedStatus, keyword,
        startDate, endDate, (page - 1) * size, size);
    log.info("告警列表查询完成 page={} size={} level={} status={} keyword={} total={}",
        page, size, resolvedLevel, resolvedStatus, keyword, total);
    return new PageVO<>(total, page, size, records);
  }

  /**
   * 告警详情：返回处理时间线并标记已读。
   *
   * @param id 告警 id
   * @return 告警详情
   */
  public AlertVO detail(long id) {
    AlertVO alert = require(id);
    alertRepository.markRead(id);
    List<AlertStepVO> steps = alertRepository.findSteps(id);
    log.info("告警详情查询完成 id={} code={} steps={}", id, alert.code(), steps.size());
    return withSteps(alert, steps);
  }

  /**
   * 告警统计。
   *
   * @return 统计结果
   */
  public AlertStatsVO stats() {
    AlertStatsVO stats = alertRepository.stats();
    log.info("告警统计查询完成 total={} unhandled={} today={}",
        stats.total(), stats.unhandled(), stats.today());
    return stats;
  }

  /**
   * 认领告警：状态由未处理转为处理中。
   *
   * @param id     告警 id
   * @param userId 当前登录用户 id
   * @return 流转后的告警
   */
  public AlertVO claim(long id, Long userId) {
    AlertVO alert = requireActive(id);
    if (userId == null) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "无法获取当前登录用户");
    }
    String name = userName(userId);
    LocalDateTime now = LocalDateTime.now();
    alertRepository.claim(id, userId, now);
    alertRepository.advanceStep(id, name + " 认领告警", now);
    log.info("告警认领完成 id={} code={} userId={}", id, alert.code(), userId);
    return detail(id);
  }

  /**
   * 派单告警：指定处理人，状态转为已派单。
   *
   * @param id      告警 id
   * @param request 派单请求
   * @return 流转后的告警
   */
  public AlertVO assign(long id, AlertAssignRequest request) {
    AlertVO alert = requireActive(id);
    String assignee = userName(request.assigneeId());
    LocalDateTime now = LocalDateTime.now();
    alertRepository.assign(id, request.assigneeId(), now);
    alertRepository.advanceStep(id, "管理员派单给 " + assignee, now);
    if (StringUtils.hasText(request.opinion())) {
      alertRepository.appendStep(id, "派单说明：" + request.opinion().trim(), now, true);
    }
    alertRepository.appendStep(id, "等待 " + assignee + " 处理反馈", null, false);
    log.info("告警派单完成 id={} code={} assigneeId={} assignee={}",
        id, alert.code(), request.assigneeId(), assignee);
    return detail(id);
  }

  /**
   * 处理告警：填写处理意见与结果。
   *
   * @param id      告警 id
   * @param request 处理请求
   * @return 流转后的告警
   */
  public AlertVO handle(long id, AlertHandleRequest request) {
    AlertVO alert = requireActive(id);
    String opinion = request.opinion().trim();
    LocalDateTime now = LocalDateTime.now();
    alertRepository.handle(id, opinion, request.result().trim());
    alertRepository.advanceStep(id, "填写处理意见：" + opinion, now);
    log.info("告警处理完成 id={} code={} result={}", id, alert.code(), request.result());
    return detail(id);
  }

  /**
   * 归档告警：状态转为已归档，闭环结束。
   *
   * @param id      告警 id
   * @param request 归档请求
   * @return 流转后的告警
   */
  public AlertVO archive(long id, AlertArchiveRequest request) {
    AlertVO alert = requireActive(id);
    String result = request.result().trim();
    LocalDateTime now = LocalDateTime.now();
    alertRepository.archive(id, result);
    alertRepository.advanceStep(id, "归档闭环（" + result + "）", now);
    log.info("告警归档完成 id={} code={} result={}", id, alert.code(), result);
    return detail(id);
  }

  private AlertVO require(long id) {
    return alertRepository.findById(id)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "告警不存在"));
  }

  private AlertVO requireActive(long id) {
    AlertVO alert = require(id);
    if (STATUS_ARCHIVED.equals(alert.status())) {
      throw new BusinessException(ErrorCode.TASK_STATUS_INVALID, "告警已归档，不能再流转");
    }
    return alert;
  }

  private String userName(long userId) {
    Optional<String> name = alertRepository.findUserName(userId);
    if (name.isEmpty()) {
      throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "用户不存在");
    }
    return name.get();
  }

  private String resolveEnum(String value, Set<String> allowed, String label) {
    if (!StringUtils.hasText(value)) {
      return null;
    }
    String resolved = value.trim().toLowerCase(Locale.ROOT);
    if (!allowed.contains(resolved)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          label + "仅支持 " + String.join("/", allowed));
    }
    return resolved;
  }

  private AlertVO withSteps(AlertVO alert, List<AlertStepVO> steps) {
    return new AlertVO(
        alert.id(),
        alert.code(),
        alert.level(),
        alert.type(),
        alert.title(),
        alert.content(),
        alert.device(),
        alert.parcel(),
        alert.time(),
        alert.status(),
        true,
        alert.claimBy(),
        alert.opinion(),
        alert.result(),
        alert.abnormalValue(),
        alert.rule(),
        steps);
  }
}
