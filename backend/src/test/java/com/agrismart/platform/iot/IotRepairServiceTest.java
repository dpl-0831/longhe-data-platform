package com.agrismart.platform.iot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.iot.dto.RepairAssignRequest;
import com.agrismart.platform.iot.dto.RepairCompleteRequest;
import com.agrismart.platform.iot.dto.RepairVerifyRequest;
import com.agrismart.platform.iot.repository.IotRepairRepository;
import com.agrismart.platform.iot.repository.IotRepairRepository.RepairRow;
import com.agrismart.platform.iot.service.IotRepairService;
import com.agrismart.platform.iot.vo.RepairVerifyVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 维修工单业务服务单元测试。
 *
 * <p>覆盖状态机校验（仅维修中可完工、仅待验收可验收）与验收通过分支。</p>
 */
@ExtendWith(MockitoExtension.class)
class IotRepairServiceTest {

  @Mock
  private IotRepairRepository repairRepository;

  @Spy
  private ObjectMapper objectMapper = new ObjectMapper();

  @InjectMocks
  private IotRepairService repairService;

  @Test
  @DisplayName("派单：工单非待派单状态，返回 40907")
  void assignStatusInvalid() {
    when(repairRepository.findById(2)).thenReturn(Optional.of(row(2, "assigned")));

    BusinessException exception = assertThrows(BusinessException.class,
        () -> repairService.assign(2, new RepairAssignRequest("李伟", "尽快处理")));
    assertEquals(ErrorCode.TASK_STATUS_INVALID, exception.getErrorCode());
  }

  @Test
  @DisplayName("完工：工单非维修中状态，返回 40907")
  void completeStatusInvalid() {
    when(repairRepository.findById(1)).thenReturn(Optional.of(row(1, "pending")));

    RepairCompleteRequest request = new RepairCompleteRequest(
        List.of("https://cdn.agrismart.cn/repair/003.jpg"),
        "接线松动", "重新压接", "防水接头 ×1", 1.0);
    BusinessException exception = assertThrows(BusinessException.class,
        () -> repairService.complete(1, request, 5L));
    assertEquals(ErrorCode.TASK_STATUS_INVALID, exception.getErrorCode());
  }

  @Test
  @DisplayName("完工：非被派单人提交，返回 40300")
  void completeNotAssignee() {
    when(repairRepository.findById(3)).thenReturn(Optional.of(row(3, "repairing", 5L)));

    RepairCompleteRequest request = new RepairCompleteRequest(
        List.of("https://cdn.agrismart.cn/repair/003.jpg"),
        "接线松动", "重新压接", "防水接头 ×1", 1.0);
    BusinessException exception = assertThrows(BusinessException.class,
        () -> repairService.complete(3, request, 9L));
    assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
  }

  @Test
  @DisplayName("验收：工单非待验收状态，返回 40907")
  void verifyStatusInvalid() {
    when(repairRepository.findById(1)).thenReturn(Optional.of(row(1, "pending")));

    BusinessException exception = assertThrows(BusinessException.class,
        () -> repairService.verify(1, new RepairVerifyRequest("pass", "一致"), 2L));
    assertEquals(ErrorCode.TASK_STATUS_INVALID, exception.getErrorCode());
  }

  @Test
  @DisplayName("验收通过：状态更新为 verified，记录验收人")
  void verifyPass() {
    when(repairRepository.findById(4)).thenReturn(Optional.of(row(4, "verifying")));
    when(repairRepository.findUserName(2L)).thenReturn(Optional.of("园区主管·王管理"));

    RepairVerifyVO result = repairService.verify(
        4, new RepairVerifyRequest("pass", "现场照片与描述一致"), 2L);

    assertEquals("verified", result.status());
    assertEquals("园区主管·王管理", result.verifiedBy());
    verify(repairRepository).verifyPass(eq(4L), eq(2L), eq("现场照片与描述一致"), any());
  }

  @Test
  @DisplayName("验收驳回：回到待验收状态 completed")
  void verifyReject() {
    when(repairRepository.findById(4)).thenReturn(Optional.of(row(4, "verifying")));
    when(repairRepository.findUserName(2L)).thenReturn(Optional.of("园区主管·王管理"));

    RepairVerifyVO result = repairService.verify(
        4, new RepairVerifyRequest("reject", "照片不清晰"), 2L);

    assertEquals("completed", result.status());
    verify(repairRepository).verifyReject(eq(4L), eq(2L), eq("照片不清晰"), any());
  }

  private RepairRow row(long id, String status) {
    LocalDateTime now = LocalDateTime.now();
    return new RepairRow(id, "RO-20261203-001", "DEV-1004", "滴灌控制器", "阀门无法关闭",
        "normal", status, now, "园区主管·王管理", null, null, null,
        null, null, null, null, null, null, null, null);
  }

  private RepairRow row(long id, String status, Long assigneeId) {
    LocalDateTime now = LocalDateTime.now();
    return new RepairRow(id, "RO-20261203-001", "DEV-1004", "滴灌控制器", "阀门无法关闭",
        "normal", status, now, "园区主管·王管理", null, assigneeId, null,
        null, null, null, null, null, null, null, null);
  }
}
