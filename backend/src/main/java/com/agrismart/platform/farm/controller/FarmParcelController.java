package com.agrismart.platform.farm.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.farm.dto.ParcelRequest;
import com.agrismart.platform.farm.service.FarmParcelService;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.farm.vo.ParcelVO;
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
 * 地块管理接口。
 *
 * <p>最终路径为 /api/v1/farm/parcels，提供地块分页查询、详情、新增、编辑与删除。</p>
 */
@RestController
@RequestMapping("/v1/farm/parcels")
public class FarmParcelController {

  private final FarmParcelService parcelService;

  public FarmParcelController(FarmParcelService parcelService) {
    this.parcelService = parcelService;
  }

  /**
   * 地块列表。
   *
   * @param page    页码，默认 1
   * @param size    每页条数，默认 10
   * @param status  状态过滤，可为空
   * @param keyword 编号/名称/位置关键字，可为空
   * @param parkId  园区过滤，可为空
   * @return 地块分页数据
   */
  @GetMapping
  public ApiResponse<PageVO<ParcelVO>> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) Long parkId) {
    return ApiResponse.success(parcelService.list(page, size, status, keyword, parkId));
  }

  /**
   * 地块详情。
   *
   * @param id 地块 id
   * @return 地块记录
   */
  @GetMapping("/{id}")
  public ApiResponse<ParcelVO> detail(@PathVariable long id) {
    return ApiResponse.success(parcelService.detail(id));
  }

  /**
   * 新增地块。
   *
   * @param request 新增请求
   * @return 新增后的地块
   */
  @PostMapping
  public ApiResponse<ParcelVO> create(@Valid @RequestBody ParcelRequest request) {
    return ApiResponse.success(parcelService.create(request));
  }

  /**
   * 编辑地块。
   *
   * @param id      地块 id
   * @param request 编辑请求
   * @return 编辑后的地块
   */
  @PutMapping("/{id}")
  public ApiResponse<ParcelVO> update(@PathVariable long id,
      @Valid @RequestBody ParcelRequest request) {
    return ApiResponse.success(parcelService.update(id, request));
  }

  /**
   * 删除地块。
   *
   * @param id 地块 id
   * @return 空数据响应
   */
  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@PathVariable long id) {
    parcelService.delete(id);
    return ApiResponse.success(null);
  }
}
