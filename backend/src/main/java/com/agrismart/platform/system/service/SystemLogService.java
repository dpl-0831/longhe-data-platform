package com.agrismart.platform.system.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.system.repository.SystemLogRepository;
import com.agrismart.platform.system.vo.LogListVO;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 操作日志业务服务。
 *
 * <p>对应接口设计报告 5.15：按模块、执行结果、关键字与日期范围分页查询；
 * 同时为系统管理变更操作写入审计日志。</p>
 */
@Service
public class SystemLogService {

  private static final Logger log = LoggerFactory.getLogger(SystemLogService.class);

  /** 系统管理操作所属模块名称 */
  private static final String SYSTEM_MODULE = "系统管理";

  private final SystemLogRepository logRepository;

  public SystemLogService(SystemLogRepository logRepository) {
    this.logRepository = logRepository;
  }

  /**
   * 操作日志分页查询。
   *
   * @param page      页码
   * @param size      每页条数
   * @param keyword   操作人/模块/内容关键字，可为空
   * @param module    操作模块，可为空
   * @param status    执行结果，可为空
   * @param startDate 开始日期，可为空
   * @param endDate   结束日期，可为空
   * @return 日志列表
   */
  public LogListVO list(int page, int size, String keyword, String module, String status,
      LocalDate startDate, LocalDate endDate) {
    String resolvedStatus = resolveStatus(status);
    LocalDateTime startTime = startDate == null ? null : startDate.atStartOfDay();
    LocalDateTime endTime = endDate == null ? null : endDate.plusDays(1).atStartOfDay();
    if (startTime != null && endTime != null && !startTime.isBefore(endTime)) {
      throw new BusinessException(ErrorCode.EXPORT_PARAM_INVALID, "开始日期不能晚于结束日期");
    }

    long total = logRepository.count(keyword, module, resolvedStatus, startTime, endTime);
    List<LogListVO.Item> records = logRepository
        .findPage(keyword, module, resolvedStatus, startTime, endTime, (page - 1) * size, size)
        .stream()
        .map(row -> new LogListVO.Item(
            row.id(),
            row.operatorName() == null ? "系统" : row.operatorName(),
            row.ip(),
            row.module(),
            row.content(),
            row.duration(),
            TimeFormats.dateTime(row.createdAt()),
            row.status()))
        .toList();
    log.info("操作日志查询完成 page={} size={} module={} status={} total={}",
        page, size, module, resolvedStatus, total);
    return new LogListVO(total, page, size, records);
  }

  /**
   * 写入系统管理审计日志。
   *
   * @param operatorId 操作人 id，可为空
   * @param module     操作模块
   * @param content    操作内容
   * @param status     执行结果 success/fail
   */
  public void record(Long operatorId, String module, String content, String status) {
    long id = operatorId == null ? 0L : operatorId;
    logRepository.append(id, null, module, content, status, 0);
  }

  /**
   * 写入默认模块（系统管理）的审计日志。
   *
   * @param operatorId 操作人 id，可为空
   * @param content    操作内容
   */
  public void recordSystem(Long operatorId, String content) {
    record(operatorId, SYSTEM_MODULE, content, "success");
  }

  private String resolveStatus(String status) {
    if (!StringUtils.hasText(status)) {
      return null;
    }
    String value = status.trim().toLowerCase(Locale.ROOT);
    if (!"success".equals(value) && !"fail".equals(value)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "执行结果仅支持 success/fail");
    }
    return value;
  }
}
