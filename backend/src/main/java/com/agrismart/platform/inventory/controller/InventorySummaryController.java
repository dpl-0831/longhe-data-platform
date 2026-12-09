package com.agrismart.platform.inventory.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.inventory.service.InventoryService;
import com.agrismart.platform.inventory.vo.SummaryVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 库存汇总接口。
 *
 * <p>最终路径为 /api/v1/inventory/summary，供工作台农资卡片与库存预警使用。</p>
 */
@RestController
@RequestMapping("/v1/inventory/summary")
public class InventorySummaryController {

  private final InventoryService inventoryService;

  public InventorySummaryController(InventoryService inventoryService) {
    this.inventoryService = inventoryService;
  }

  /**
   * 库存汇总与低库存预警。
   *
   * @return 汇总结果
   */
  @GetMapping
  public ApiResponse<SummaryVO> summary() {
    return ApiResponse.success(inventoryService.summary());
  }
}
