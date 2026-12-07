package com.agrismart.platform.farm.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.farm.dto.ParcelRequest;
import com.agrismart.platform.farm.repository.FarmParcelRepository;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.farm.vo.ParcelVO;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 地块业务服务。
 *
 * <p>对应生产农事模块地块管理：分页查询、详情、新增、编辑与删除。
 * 地块编号在模块内唯一，重复时返回 40908；种植周期日期统一按 yyyy-MM-dd 校验。</p>
 */
@Service
public class FarmParcelService {

  private static final Logger log = LoggerFactory.getLogger(FarmParcelService.class);

  private static final Set<String> STATUSES = Set.of("planting", "fallow", "idle");

  private final FarmParcelRepository parcelRepository;

  public FarmParcelService(FarmParcelRepository parcelRepository) {
    this.parcelRepository = parcelRepository;
  }

  /**
   * 地块列表。
   *
   * @param page    页码
   * @param size    每页条数
   * @param status  状态过滤，可为空
   * @param keyword 关键字，可为空
   * @param parkId  园区过滤，可为空
   * @return 分页结果
   */
  public PageVO<ParcelVO> list(int page, int size, String status, String keyword, Long parkId) {
    String resolved = resolveStatus(status);
    long total = parcelRepository.count(resolved, keyword, parkId);
    List<ParcelVO> records = parcelRepository.find(resolved, keyword, parkId,
        (page - 1) * size, size);
    log.info("地块列表查询完成 page={} size={} status={} keyword={} parkId={} total={}",
        page, size, resolved, keyword, parkId, total);
    return new PageVO<>(total, page, size, records);
  }

  /**
   * 地块详情。
   *
   * @param id 地块 id
   * @return 地块记录
   */
  public ParcelVO detail(long id) {
    return requireParcel(id);
  }

  /**
   * 新增地块。
   *
   * @param request 新增请求
   * @return 新增后的地块
   */
  public ParcelVO create(ParcelRequest request) {
    String code = StringUtils.hasText(request.code()) ? request.code().trim()
        : parcelRepository.nextCode();
    if (parcelRepository.existsCode(code, null)) {
      throw new BusinessException(ErrorCode.DATA_DUPLICATED, "地块编号已存在");
    }
    if (!parcelRepository.existsPark(request.parkId())) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "所属园区不存在");
    }
    LocalDate periodStart = parseDate(request.periodStart(), "周期开始日期");
    LocalDate periodEnd = parseDate(request.periodEnd(), "周期结束日期");
    validatePeriod(periodStart, periodEnd);
    String status = StringUtils.hasText(request.status())
        ? resolveStatus(request.status()) : "planting";

    long id = parcelRepository.insert(code, request.name().trim(), request.parkId(),
        trimToNull(request.location()), request.area(), trimToNull(request.soil()),
        trimToNull(request.crop()), periodStart, periodEnd, status, request.ownerId(),
        trimToNull(request.remark()));
    log.info("新增地块完成 id={} code={} name={} parkId={}", id, code, request.name(),
        request.parkId());
    return requireParcel(id);
  }

  /**
   * 编辑地块。
   *
   * @param id      地块 id
   * @param request 编辑请求
   * @return 编辑后的地块
   */
  public ParcelVO update(long id, ParcelRequest request) {
    ParcelVO existing = requireParcel(id);
    String code = StringUtils.hasText(request.code()) ? request.code().trim() : existing.code();
    if (parcelRepository.existsCode(code, id)) {
      throw new BusinessException(ErrorCode.DATA_DUPLICATED, "地块编号已存在");
    }
    if (!parcelRepository.existsPark(request.parkId())) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "所属园区不存在");
    }
    LocalDate periodStart = parseDate(request.periodStart(), "周期开始日期");
    LocalDate periodEnd = parseDate(request.periodEnd(), "周期结束日期");
    validatePeriod(periodStart, periodEnd);
    String status = StringUtils.hasText(request.status())
        ? resolveStatus(request.status()) : existing.status();
    Long ownerId = request.ownerId() == null ? existing.ownerId() : request.ownerId();

    parcelRepository.update(id, code, request.name().trim(), request.parkId(),
        trimToNull(request.location()), request.area(), trimToNull(request.soil()),
        trimToNull(request.crop()), periodStart, periodEnd, status, ownerId,
        trimToNull(request.remark()));
    log.info("编辑地块完成 id={} code={} name={}", id, code, request.name());
    return requireParcel(id);
  }

  /**
   * 删除地块。
   *
   * @param id 地块 id
   */
  public void delete(long id) {
    ParcelVO parcel = requireParcel(id);
    parcelRepository.deleteById(id);
    log.info("删除地块完成 id={} code={} name={}", id, parcel.code(), parcel.name());
  }

  private ParcelVO requireParcel(long id) {
    return parcelRepository.findById(id)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "地块不存在"));
  }

  private String resolveStatus(String status) {
    if (!StringUtils.hasText(status)) {
      return null;
    }
    String value = status.trim().toLowerCase(Locale.ROOT);
    if (!STATUSES.contains(value)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "地块状态仅支持 planting/fallow/idle");
    }
    return value;
  }

  private LocalDate parseDate(String value, String field) {
    if (!StringUtils.hasText(value)) {
      return null;
    }
    try {
      return LocalDate.parse(value.trim());
    } catch (DateTimeParseException exception) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          field + "格式应为 yyyy-MM-dd");
    }
  }

  private void validatePeriod(LocalDate start, LocalDate end) {
    if (start != null && end != null && end.isBefore(start)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "周期结束日期不能早于开始日期");
    }
  }

  private String trimToNull(String value) {
    return StringUtils.hasText(value) ? value.trim() : null;
  }
}
