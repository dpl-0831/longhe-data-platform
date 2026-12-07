package com.agrismart.platform.farm.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.farm.dto.StaffRequest;
import com.agrismart.platform.farm.service.FarmStaffService;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.farm.vo.StaffVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 员工档案接口。
 *
 * <p>最终路径为 /api/v1/farm/staff，提供员工分页查询、详情、新增、编辑与删除。</p>
 */
@RestController
@RequestMapping("/v1/farm/staff")
public class FarmStaffController {

  private final FarmStaffService staffService;

  public FarmStaffController(FarmStaffService staffService) {
    this.staffService = staffService;
  }

  /**
   * 员工列表。
   *
   * @param page    页码，默认 1
   * @param size    每页条数，默认 10
   * @param status  状态过滤，可为空
   * @param post    岗位过滤，可为空
   * @param keyword 工号/姓名/手机号关键字，可为空
   * @param parkId  园区过滤，可为空
   * @return 员工分页数据
   */
  @GetMapping
  public ApiResponse<PageVO<StaffVO>> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String post,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) Long parkId) {
    return ApiResponse.success(staffService.list(page, size, status, post, keyword, parkId));
  }

  /**
   * 员工详情。
   *
   * @param id 员工 id
   * @return 员工记录
   */
  @GetMapping("/{id}")
  public ApiResponse<StaffVO> detail(@PathVariable long id) {
    return ApiResponse.success(staffService.detail(id));
  }

  /**
   * 新增员工。
   *
   * @param request 新增请求
   * @return 新增后的员工
   */
  @PostMapping
  public ApiResponse<StaffVO> create(@Valid @RequestBody StaffRequest request) {
    return ApiResponse.success(staffService.create(request));
  }

  /**
   * 编辑员工。
   *
   * @param id      员工 id
   * @param request 编辑请求
   * @return 编辑后的员工
   */
  @PutMapping("/{id}")
  public ApiResponse<StaffVO> update(@PathVariable long id,
      @Valid @RequestBody StaffRequest request) {
    return ApiResponse.success(staffService.update(id, request));
  }

  /**
   * 删除员工。
   *
   * @param id 员工 id
   * @return 空数据响应
   */
  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@PathVariable long id) {
    staffService.delete(id);
    return ApiResponse.success(null);
  }
}
