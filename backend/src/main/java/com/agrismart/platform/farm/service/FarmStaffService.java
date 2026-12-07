package com.agrismart.platform.farm.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.farm.dto.StaffRequest;
import com.agrismart.platform.farm.repository.FarmParcelRepository;
import com.agrismart.platform.farm.repository.FarmStaffRepository;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.farm.vo.StaffVO;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 员工档案业务服务。
 *
 * <p>对应生产农事模块人员管理：分页查询、详情、新增、编辑与删除。
 * 工号在模块内唯一，重复返回 40908；岗位仅支持 农户/工人/技术员。</p>
 */
@Service
public class FarmStaffService {

  private static final Logger log = LoggerFactory.getLogger(FarmStaffService.class);

  private static final Set<String> POSTS = Set.of("农户", "工人", "技术员");
  private static final Set<String> STATUSES = Set.of("active", "resigned");

  private final FarmStaffRepository staffRepository;
  private final FarmParcelRepository parcelRepository;

  public FarmStaffService(FarmStaffRepository staffRepository,
      FarmParcelRepository parcelRepository) {
    this.staffRepository = staffRepository;
    this.parcelRepository = parcelRepository;
  }

  /**
   * 员工列表。
   *
   * @param page    页码
   * @param size    每页条数
   * @param status  状态过滤，可为空
   * @param post    岗位过滤，可为空
   * @param keyword 关键字，可为空
   * @param parkId  园区过滤，可为空
   * @return 分页结果
   */
  public PageVO<StaffVO> list(int page, int size, String status, String post, String keyword,
      Long parkId) {
    String resolvedStatus = resolveStatus(status);
    long total = staffRepository.count(resolvedStatus, post, keyword, parkId);
    List<StaffVO> records = staffRepository.find(resolvedStatus, post, keyword, parkId,
        (page - 1) * size, size);
    log.info("员工列表查询完成 page={} size={} status={} post={} keyword={} total={}",
        page, size, resolvedStatus, post, keyword, total);
    return new PageVO<>(total, page, size, records);
  }

  /**
   * 员工详情。
   *
   * @param id 员工 id
   * @return 员工记录
   */
  public StaffVO detail(long id) {
    return requireStaff(id);
  }

  /**
   * 新增员工。
   *
   * @param request 新增请求
   * @return 新增后的员工
   */
  public StaffVO create(StaffRequest request) {
    String no = StringUtils.hasText(request.no()) ? request.no().trim()
        : staffRepository.nextNo();
    if (staffRepository.existsNo(no, null)) {
      throw new BusinessException(ErrorCode.DATA_DUPLICATED, "工号已存在");
    }
    String post = validatePost(request.post());
    if (!parcelRepository.existsPark(request.parkId())) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "所属园区不存在");
    }
    String status = StringUtils.hasText(request.status())
        ? resolveStatus(request.status()) : "active";
    BigDecimal monthHours = request.monthHours() == null
        ? BigDecimal.ZERO : request.monthHours();

    long id = staffRepository.insert(no, request.name().trim(), post, request.parkId(),
        request.phone().trim(), monthHours, status);
    log.info("新增员工完成 id={} no={} name={} post={}", id, no, request.name(), post);
    return requireStaff(id);
  }

  /**
   * 编辑员工。
   *
   * @param id      员工 id
   * @param request 编辑请求
   * @return 编辑后的员工
   */
  public StaffVO update(long id, StaffRequest request) {
    StaffVO existing = requireStaff(id);
    String no = StringUtils.hasText(request.no()) ? request.no().trim() : existing.no();
    if (staffRepository.existsNo(no, id)) {
      throw new BusinessException(ErrorCode.DATA_DUPLICATED, "工号已存在");
    }
    String post = validatePost(request.post());
    if (!parcelRepository.existsPark(request.parkId())) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "所属园区不存在");
    }
    String status = StringUtils.hasText(request.status())
        ? resolveStatus(request.status()) : existing.status();
    BigDecimal monthHours = request.monthHours() == null
        ? existing.monthHours() : request.monthHours();

    staffRepository.update(id, no, request.name().trim(), post, request.parkId(),
        request.phone().trim(), monthHours, status);
    log.info("编辑员工完成 id={} no={} name={}", id, no, request.name());
    return requireStaff(id);
  }

  /**
   * 删除员工。
   *
   * @param id 员工 id
   */
  public void delete(long id) {
    StaffVO staff = requireStaff(id);
    staffRepository.deleteById(id);
    log.info("删除员工完成 id={} no={} name={}", id, staff.no(), staff.name());
  }

  private StaffVO requireStaff(long id) {
    return staffRepository.findById(id)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "员工不存在"));
  }

  private String validatePost(String post) {
    String value = post == null ? "" : post.trim();
    if (!POSTS.contains(value)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "岗位仅支持：农户/工人/技术员");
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
          "员工状态仅支持 active/resigned");
    }
    return value;
  }
}
