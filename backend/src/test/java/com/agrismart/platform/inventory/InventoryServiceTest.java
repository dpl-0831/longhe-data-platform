package com.agrismart.platform.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.inventory.dto.MaterialRequest;
import com.agrismart.platform.inventory.dto.RecordRequest;
import com.agrismart.platform.inventory.repository.InventoryRepository;
import com.agrismart.platform.inventory.service.InventoryService;
import com.agrismart.platform.inventory.vo.MaterialVO;
import com.agrismart.platform.inventory.vo.RecordVO;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 农资库存业务服务单元测试。
 *
 * <p>覆盖出库超量条件扣减失败（40901）、物料名称重复（40908）、物料不存在（40401）、
 * 入库成功回显与出入库类型大小写归一。</p>
 */
@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

  @Mock
  private InventoryRepository inventoryRepository;

  @InjectMocks
  private InventoryService inventoryService;

  @Test
  @DisplayName("出库：库存不足条件扣减失败，返回 40901 且不写流水")
  void outOfStock() {
    when(inventoryRepository.findMaterial(1L))
        .thenReturn(Optional.of(material(1L, "复合肥", 10, "袋")));
    when(inventoryRepository.adjustStock(1L, -20D)).thenReturn(0);

    BusinessException exception = assertThrows(BusinessException.class,
        () -> inventoryService.createRecord(
            new RecordRequest(1L, "OUT", 20D, "张三", LocalDate.of(2026, 12, 9))));

    assertEquals(ErrorCode.STOCK_INSUFFICIENT, exception.getErrorCode());
    assertEquals("库存不足，当前库存 10.0袋", exception.getMessage());
    verify(inventoryRepository, never()).insertRecord(anyLong(), any(), anyDouble(),
        any(), any());
  }

  @Test
  @DisplayName("出库：物料不存在，返回 40401")
  void materialNotFound() {
    when(inventoryRepository.findMaterial(99L)).thenReturn(Optional.empty());

    BusinessException exception = assertThrows(BusinessException.class,
        () -> inventoryService.createRecord(
            new RecordRequest(99L, "OUT", 1D, null, null)));
    assertEquals(ErrorCode.RESOURCE_NOT_FOUND, exception.getErrorCode());
  }

  @Test
  @DisplayName("入库：类型小写自动归一为 IN，返回新流水")
  void inboundNormalizesType() {
    when(inventoryRepository.findMaterial(1L))
        .thenReturn(Optional.of(material(1L, "复合肥", 10, "袋")));
    when(inventoryRepository.adjustStock(1L, 5D)).thenReturn(1);
    when(inventoryRepository.insertRecord(eq(1L), eq("IN"), eq(5D), eq("李四"),
        eq(LocalDate.of(2026, 12, 9)))).thenReturn(77L);
    when(inventoryRepository.findRecord(77L)).thenReturn(Optional.of(
        new RecordVO(77L, 1L, "复合肥", "IN", 5D, "李四", "2026-12-09 10:00:00")));

    RecordVO created = inventoryService.createRecord(
        new RecordRequest(1L, "in", 5D, "李四", LocalDate.of(2026, 12, 9)));

    assertEquals(77L, created.id());
    assertEquals("IN", created.type());
    assertEquals(5D, created.qty());
  }

  @Test
  @DisplayName("出库：发生日期缺省取当天")
  void recordDefaultsOccurrenceDate() {
    when(inventoryRepository.findMaterial(2L))
        .thenReturn(Optional.of(material(2L, "地膜", 100, "卷")));
    when(inventoryRepository.adjustStock(2L, -1D)).thenReturn(1);
    when(inventoryRepository.insertRecord(eq(2L), eq("OUT"), eq(1D), eq("王五"),
        any(LocalDate.class))).thenReturn(78L);
    when(inventoryRepository.findRecord(78L)).thenReturn(Optional.of(
        new RecordVO(78L, 2L, "地膜", "OUT", 1D, "王五", "2026-12-09 11:00:00")));

    RecordVO created = inventoryService.createRecord(
        new RecordRequest(2L, "OUT", 1D, "王五", null));

    assertEquals(78L, created.id());
    verify(inventoryRepository).insertRecord(eq(2L), eq("OUT"), eq(1D), eq("王五"),
        eq(LocalDate.now()));
  }

  @Test
  @DisplayName("新增物料：名称重复，返回 40908")
  void createDuplicateName() {
    when(inventoryRepository.existsName("复合肥", null)).thenReturn(true);

    BusinessException exception = assertThrows(BusinessException.class,
        () -> inventoryService.createMaterial(new MaterialRequest(
            "复合肥", "化肥", "50kg/袋", "袋", 100D, 20D)));
    assertEquals(ErrorCode.DATA_DUPLICATED, exception.getErrorCode());
    verify(inventoryRepository, never()).insertMaterial(any(), any(), any(), any(),
        anyDouble(), anyDouble());
  }

  @Test
  @DisplayName("新增物料：初始库存缺省为 0，回显新记录")
  void createMaterialDefaultStock() {
    when(inventoryRepository.existsName("新物料", null)).thenReturn(false);
    when(inventoryRepository.findMaterialByName("新物料")).thenReturn(Optional.of(
        new MaterialVO(9L, "新物料", "种子", "", "袋", 0D, 5D, "low",
            "2026-12-09 12:00:00")));

    MaterialVO created = inventoryService.createMaterial(new MaterialRequest(
        "新物料", "种子", null, "袋", null, 5D));

    verify(inventoryRepository).insertMaterial("新物料", "种子", null, "袋", 0D, 5D);
    assertEquals(9L, created.id());
    assertEquals("low", created.status());
  }

  /**
   * 构造测试用物料。
   */
  private MaterialVO material(long id, String name, double stock, String unit) {
    return new MaterialVO(id, name, "化肥", "50kg/袋", unit, stock, 20D,
        stock <= 20 ? "low" : "normal", "2026-12-01 09:00:00");
  }
}
