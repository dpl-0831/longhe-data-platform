package com.agrismart.platform.inventory.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.inventory.service.InventoryService;
import com.agrismart.platform.inventory.vo.PesticideVO;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 农药使用台账接口。
 *
 * <p>最终路径为 /api/v1/inventory/pesticide-ledger，数据取自 farm_pesticide_usage，
 * 支持按地块、农药名称与使用日期范围筛选。</p>
 */
@RestController
@RequestMapping("/v1/inventory/pesticide-ledger")
public class InventoryPesticideController {

  private final InventoryService inventoryService;

  public InventoryPesticideController(InventoryService inventoryService) {
    this.inventoryService = inventoryService;
  }

  /**
   * 农药台账列表。
   *
   * @param page      页码，默认 1
   * @param size      每页条数，默认 10
   * @param parcelId  地块 id，可为空
   * @param keyword   农药名称/登记证号关键字，可为空
   * @param startDate 使用日期起，可为空
   * @param endDate   使用日期止，可为空
   * @return 台账分页数据
   */
  @GetMapping
  public ApiResponse<PageVO<PesticideVO>> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) Long parcelId,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) LocalDate startDate,
      @RequestParam(required = false) LocalDate endDate) {
    return ApiResponse.success(
        inventoryService.listPesticides(page, size, parcelId, keyword, startDate, endDate));
  }
}
