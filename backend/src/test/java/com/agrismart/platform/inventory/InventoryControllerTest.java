package com.agrismart.platform.inventory;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.exception.GlobalExceptionHandler;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.inventory.controller.InventoryMaterialController;
import com.agrismart.platform.inventory.controller.InventoryRecordController;
import com.agrismart.platform.inventory.service.InventoryService;
import com.agrismart.platform.inventory.vo.MaterialVO;
import com.agrismart.platform.inventory.vo.RecordVO;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 农资库存接口 Web 层单元测试。
 *
 * <p>覆盖出入库记录列表、出库超量 40901、登记参数校验 42200，
 * 以及物料新增的分类白名单与名称重复 40908。</p>
 */
@WebMvcTest(controllers = {InventoryMaterialController.class, InventoryRecordController.class},
    properties = "agrismart.auth.enabled=false")
@Import(GlobalExceptionHandler.class)
class InventoryControllerTest {

  private static final MediaType JSON = MediaType.APPLICATION_JSON;

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private InventoryService inventoryService;

  @Test
  @DisplayName("出入库记录列表：HTTP 200，返回分页与记录")
  void recordListSuccess() throws Exception {
    when(inventoryService.listRecords(1, 10, null, null, null, null, null))
        .thenReturn(new PageVO<>(11, 1, 10, List.of(new RecordVO(
            1L, 1L, "复合肥", "OUT", 5, "张三", "2026-12-08 14:00:00"))));

    mockMvc.perform(get("/v1/inventory/records"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.total").value(11))
        .andExpect(jsonPath("$.data.records[0].material").value("复合肥"))
        .andExpect(jsonPath("$.data.records[0].type").value("OUT"));
  }

  @Test
  @DisplayName("出库登记：库存不足，HTTP 409，code=40901")
  void recordOutOfStock() throws Exception {
    when(inventoryService.createRecord(any()))
        .thenThrow(new BusinessException(ErrorCode.STOCK_INSUFFICIENT,
            "库存不足，当前库存 10.0袋"));

    mockMvc.perform(post("/v1/inventory/records")
            .contentType(JSON)
            .content("""
                {"materialId":1,"type":"OUT","qty":20,"party":"张三",
                 "occurredAt":"2026-12-09"}
                """))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value(40901))
        .andExpect(jsonPath("$.message").value("库存不足，当前库存 10.0袋"));
  }

  @Test
  @DisplayName("出入库登记：类型非法，HTTP 422，code=42200")
  void recordInvalidType() throws Exception {
    mockMvc.perform(post("/v1/inventory/records")
            .contentType(JSON)
            .content("{\"materialId\":1,\"type\":\"INBOUND\",\"qty\":5}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("出入库类型仅支持 IN/OUT"));
  }

  @Test
  @DisplayName("出入库登记：数量为 0，HTTP 422，code=42200")
  void recordZeroQty() throws Exception {
    mockMvc.perform(post("/v1/inventory/records")
            .contentType(JSON)
            .content("{\"materialId\":1,\"type\":\"IN\",\"qty\":0}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("数量必须大于 0"));
  }

  @Test
  @DisplayName("出入库登记：物料为空，HTTP 422，code=42200")
  void recordMissingMaterial() throws Exception {
    mockMvc.perform(post("/v1/inventory/records")
            .contentType(JSON)
            .content("{\"type\":\"IN\",\"qty\":5}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("物料不能为空"));
  }

  @Test
  @DisplayName("新增物料：分类不在白名单，HTTP 422，code=42200")
  void materialInvalidCategory() throws Exception {
    mockMvc.perform(post("/v1/inventory/materials")
            .contentType(JSON)
            .content("""
                {"name":"营养液","category":"其他","unit":"升","threshold":10}
                """))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("分类仅支持 种子/化肥/农药/地膜"));
  }

  @Test
  @DisplayName("新增物料：预警阈值为空，HTTP 422，code=42200")
  void materialMissingThreshold() throws Exception {
    mockMvc.perform(post("/v1/inventory/materials")
            .contentType(JSON)
            .content("{\"name\":\"营养液\",\"category\":\"化肥\",\"unit\":\"升\"}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("预警阈值不能为空"));
  }

  @Test
  @DisplayName("新增物料：名称重复，HTTP 409，code=40908")
  void materialDuplicateName() throws Exception {
    when(inventoryService.createMaterial(any()))
        .thenThrow(new BusinessException(ErrorCode.DATA_DUPLICATED, "物料名称已存在"));

    mockMvc.perform(post("/v1/inventory/materials")
            .contentType(JSON)
            .content("""
                {"name":"复合肥","category":"化肥","unit":"袋","stock":100,"threshold":20}
                """))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value(40908))
        .andExpect(jsonPath("$.message").value("物料名称已存在"));
  }

  @Test
  @DisplayName("新增物料：HTTP 200，返回新记录与低库存状态")
  void materialCreateSuccess() throws Exception {
    when(inventoryService.createMaterial(any())).thenReturn(new MaterialVO(
        7L, "营养液", "化肥", "5L/桶", "桶", 0D, 10D, "low", "2026-12-09 12:00:00"));

    mockMvc.perform(post("/v1/inventory/materials")
            .contentType(JSON)
            .content("""
                {"name":"营养液","category":"化肥","unit":"桶","threshold":10}
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.id").value(7))
        .andExpect(jsonPath("$.data.status").value("low"));
  }
}
