package com.agrismart.platform.inventory.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.inventory.dto.MaterialRequest;
import com.agrismart.platform.inventory.service.InventoryService;
import com.agrismart.platform.inventory.vo.MaterialVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 农资物料接口。
 *
 * <p>对应农资库存管理的物料主数据：列表、新增与编辑。
 * 最终路径为 /api/v1/inventory/materials。</p>
 */
@RestController
@RequestMapping("/v1/inventory/materials")
public class InventoryMaterialController {

  private final InventoryService inventoryService;

  public InventoryMaterialController(InventoryService inventoryService) {
    this.inventoryService = inventoryService;
  }

  /**
   * 物料列表。
   *
   * @param page     页码，默认 1
   * @param size     每页条数，默认 10
   * @param category 分类 种子/化肥/农药/地膜，可为空
   * @param keyword  名称/规格关键字，可为空
   * @return 物料分页数据
   */
  @GetMapping
  public ApiResponse<PageVO<MaterialVO>> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String category,
      @RequestParam(required = false) String keyword) {
    return ApiResponse.success(inventoryService.listMaterials(page, size, category, keyword));
  }

  /**
   * 新增物料。
   *
   * @param request 新增请求
   * @return 新增后的物料
   */
  @PostMapping
  public ApiResponse<MaterialVO> create(@Valid @RequestBody MaterialRequest request) {
    return ApiResponse.success(inventoryService.createMaterial(request));
  }

  /**
   * 编辑物料。
   *
   * @param id      物料 id
   * @param request 编辑请求
   * @return 编辑后的物料
   */
  @PutMapping("/{id}")
  public ApiResponse<MaterialVO> update(@PathVariable long id,
      @Valid @RequestBody MaterialRequest request) {
    return ApiResponse.success(inventoryService.updateMaterial(id, request));
  }
}
