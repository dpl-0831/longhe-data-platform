package com.agrismart.platform.farm.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.farm.dto.PlanRequest;
import com.agrismart.platform.farm.repository.FarmParcelRepository;
import com.agrismart.platform.farm.repository.FarmPlanRepository;
import com.agrismart.platform.farm.repository.FarmTaskRepository;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.farm.vo.ParcelVO;
import com.agrismart.platform.farm.vo.PlanVO;
import com.agrismart.platform.farm.vo.TaskVO;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 农事计划业务服务。
 *
 * <p>对应生产农事模块计划管理：分页查询、详情、新增、编辑、删除与计划下达。
 * 仅 pending 计划可下达，下达后生成 pending 工单且计划状态推进为 doing；
 * 重复下达返回 40907。</p>
 */
@Service
public class FarmPlanService {

  private static final Logger log = LoggerFactory.getLogger(FarmPlanService.class);

  private static final Set<String> TYPES = Set.of("播种", "施肥", "打药", "除草", "采收");
  private static final Set<String> STATUSES = Set.of("pending", "doing", "done");
  private static final Set<String> FREQUENCIES = Set.of("once", "weekly");

  private final FarmPlanRepository planRepository;
  private final FarmParcelRepository parcelRepository;
  private final FarmTaskRepository taskRepository;

  public FarmPlanService(FarmPlanRepository planRepository, FarmParcelRepository parcelRepository,
      FarmTaskRepository taskRepository) {
    this.planRepository = planRepository;
    this.parcelRepository = parcelRepository;
    this.taskRepository = taskRepository;
  }

  /**
   * 计划列表。
   *
   * @param page      页码
   * @param size      每页条数
   * @param status    状态过滤，可为空
   * @param keyword   关键字，可为空
   * @param parcelId  地块过滤，可为空
   * @param startDate 开始日期，可为空
   * @param endDate   结束日期，可为空
   * @return 分页结果
   */
  public PageVO<PlanVO> list(int page, int size, String status, String keyword, Long parcelId,
      LocalDate startDate, LocalDate endDate) {
    String resolved = resolveStatus(status);
    long total = planRepository.count(resolved, keyword, parcelId, startDate, endDate);
    List<PlanVO> records = planRepository.find(resolved, keyword, parcelId, startDate, endDate,
        (page - 1) * size, size);
    log.info("农事计划列表查询完成 page={} size={} status={} keyword={} parcelId={} total={}",
        page, size, resolved, keyword, parcelId, total);
    return new PageVO<>(total, page, size, records);
  }

  /**
   * 计划详情。
   *
   * @param id 计划 id
   * @return 计划记录
   */
  public PlanVO detail(long id) {
    return requirePlan(id);
  }

  /**
   * 新增计划。
   *
   * @param request 新增请求
   * @return 新增后的计划
   */
  public PlanVO create(PlanRequest request) {
    String type = validateType(request.type());
    requireParcel(request.parcelId());
    String status = StringUtils.hasText(request.status())
        ? resolveStatus(request.status()) : "pending";
    String frequency = normalizeFrequency(request.frequency());

    long id = planRepository.insert(request.name().trim(), type, request.parcelId(),
        trimToNull(request.crop()), request.planDate(), request.ownerId(), status,
        trimToNull(request.material()), frequency, trimToNull(request.remark()));
    log.info("新增农事计划完成 id={} name={} type={} parcelId={}", id, request.name(), type,
        request.parcelId());
    return requirePlan(id);
  }

  /**
   * 编辑计划。
   *
   * @param id      计划 id
   * @param request 编辑请求
   * @return 编辑后的计划
   */
  public PlanVO update(long id, PlanRequest request) {
    PlanVO existing = requirePlan(id);
    String type = validateType(request.type());
    requireParcel(request.parcelId());
    String status = StringUtils.hasText(request.status())
        ? resolveStatus(request.status()) : existing.status();
    String frequency = StringUtils.hasText(request.frequency())
        ? normalizeFrequency(request.frequency()) : existing.frequency();
    Long ownerId = request.ownerId() == null ? existing.ownerId() : request.ownerId();

    planRepository.update(id, request.name().trim(), type, request.parcelId(),
        trimToNull(request.crop()), request.planDate(), ownerId, status,
        trimToNull(request.material()), frequency, trimToNull(request.remark()));
    log.info("编辑农事计划完成 id={} name={} status={}", id, request.name(), status);
    return requirePlan(id);
  }

  /**
   * 删除计划。
   *
   * @param id 计划 id
   */
  public void delete(long id) {
    PlanVO plan = requirePlan(id);
    planRepository.deleteById(id);
    log.info("删除农事计划完成 id={} name={}", id, plan.name());
  }

  /**
   * 下达计划，生成待接单工单。
   *
   * @param id 计划 id
   * @return 生成的工单
   */
  public TaskVO dispatch(long id) {
    PlanVO plan = requirePlan(id);
    if (!"pending".equals(plan.status())) {
      throw new BusinessException(ErrorCode.TASK_STATUS_INVALID, "仅待执行计划可下达");
    }
    ParcelVO parcel = parcelRepository.findById(plan.parcelId())
        .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_FAILED, "关联地块不存在"));
    if (parcel.parkId() == null) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "关联地块未设置所属园区");
    }

    String code = taskRepository.nextCode();
    taskRepository.insert(code, plan.name(), plan.parcelId(), parcel.parkId(), null,
        LocalDate.parse(plan.planDate()), "pending", plan.remark());
    planRepository.updateStatus(id, "doing");

    TaskVO task = taskRepository.findByCode(code)
        .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR, "工单生成失败"));
    log.info("下达农事计划完成 planId={} taskCode={} parcelId={}", id, code, plan.parcelId());
    return task;
  }

  private PlanVO requirePlan(long id) {
    return planRepository.findById(id)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "农事计划不存在"));
  }

  private void requireParcel(long parcelId) {
    if (parcelRepository.findById(parcelId).isEmpty()) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "关联地块不存在");
    }
  }

  private String validateType(String type) {
    String value = type == null ? "" : type.trim();
    if (!TYPES.contains(value)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "计划类型仅支持：播种/施肥/打药/除草/采收");
    }
    return value;
  }

  private String resolveStatus(String status) {
    if (!StringUtils.hasText(status)) {
      return null;
    }
    String value = status.trim().toLowerCase(Locale.ROOT);
    if (!STATUSES.contains(value)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "计划状态仅支持 pending/doing/done");
    }
    return value;
  }

  private String normalizeFrequency(String frequency) {
    if (!StringUtils.hasText(frequency)) {
      return "once";
    }
    String value = frequency.trim();
    String mapped = switch (value) {
      case "单次", "一次" -> "once";
      case "每周" -> "weekly";
      default -> value.toLowerCase(Locale.ROOT);
    };
    if (!FREQUENCIES.contains(mapped)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "作业周期仅支持 once/weekly（或 单次/每周）");
    }
    return mapped;
  }

  private String trimToNull(String value) {
    return StringUtils.hasText(value) ? value.trim() : null;
  }
}
