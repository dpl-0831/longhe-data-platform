package com.agrismart.platform.inventory.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.inventory.dto.RecordRequest;
import com.agrismart.platform.inventory.service.InventoryService;
import com.agrismart.platform.inventory.vo.RecordVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 农资出入库接口。
 *
 * <p>最终路径为 /api/v1/inventory/records。出库超量返回 40901。</p>
 */
@RestController
@RequestMapping("/v1/inventory/records")
public class InventoryRecordController {

  private final InventoryService inventoryService;

  public InventoryRecordController(InventoryService inventoryService) {
    this.inventoryService = inventoryService;
  }

  /**
   * 出入库记录列表。
   *
   * @param page       页码，默认 1
   * @param size       每页条数，默认 10
   * @param type       类型 IN/OUT，可为空
   * @param materialId 物料 id，可为空
   * @param keyword    物料名/经办人关键字，可为空
   * @param startDate  发生日期起，可为空
   * @param endDate    发生日期止，可为空
   * @return 记录分页数据
   */
  @GetMapping
  public ApiResponse<PageVO<RecordVO>> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String type,
      @RequestParam(required = false) Long materialId,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) LocalDate startDate,
      @RequestParam(required = false) LocalDate endDate) {
    return ApiResponse.success(
        inventoryService.listRecords(page, size, type, materialId, keyword, startDate, endDate));
  }

  /**
   * 出入库登记。
   *
   * @param request 出入库请求
   * @return 新增的流水记录
   */
  @PostMapping
  public ApiResponse<RecordVO> create(@Valid @RequestBody RecordRequest request) {
    return ApiResponse.success(inventoryService.createRecord(request));
  }
}
