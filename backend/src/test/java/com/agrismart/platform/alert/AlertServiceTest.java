package com.agrismart.platform.alert;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.agrismart.platform.alert.dto.AlertArchiveRequest;
import com.agrismart.platform.alert.repository.AlertRepository;
import com.agrismart.platform.alert.service.AlertService;
import com.agrismart.platform.alert.vo.AlertStepVO;
import com.agrismart.platform.alert.vo.AlertVO;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.farm.vo.PageVO;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 告警业务服务单元测试。
 *
 * <p>覆盖已归档守卫（40907）、认领缺少登录用户（42200）、非法等级参数（42200）、
 * 告警不存在（40401）与详情标记已读行为。</p>
 */
@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

  @Mock
  private AlertRepository alertRepository;

  @InjectMocks
  private AlertService alertService;

  @Test
  @DisplayName("归档：已归档告警不可再流转，返回 40907")
  void archiveAlreadyArchived() {
    when(alertRepository.findById(8L)).thenReturn(Optional.of(sample("archived")));

    BusinessException exception = assertThrows(BusinessException.class,
        () -> alertService.archive(8L, new AlertArchiveRequest("已解决")));
    assertEquals(ErrorCode.TASK_STATUS_INVALID, exception.getErrorCode());
    verify(alertRepository, never()).archive(8L, "已解决");
  }

  @Test
  @DisplayName("认领：缺少当前登录用户 id，返回 42200")
  void claimMissingUserId() {
    when(alertRepository.findById(1L)).thenReturn(Optional.of(sample("unhandled")));

    BusinessException exception = assertThrows(BusinessException.class,
        () -> alertService.claim(1L, null));
    assertEquals(ErrorCode.VALIDATION_FAILED, exception.getErrorCode());
    assertEquals("无法获取当前登录用户", exception.getMessage());
    verify(alertRepository, never()).claim(anyLong(), anyLong(), any());
  }

  @Test
  @DisplayName("列表：非法告警等级参数，返回 42200 且不查库")
  void listInvalidLevel() {
    BusinessException exception = assertThrows(BusinessException.class,
        () -> alertService.list(1, 10, "high", null, null, null, null));
    assertEquals(ErrorCode.VALIDATION_FAILED, exception.getErrorCode());
    assertTrue(exception.getMessage().contains("info"));
    verify(alertRepository, never()).count(null, null, null, null, null);
  }

  @Test
  @DisplayName("详情：告警不存在，返回 40401")
  void detailNotFound() {
    when(alertRepository.findById(99L)).thenReturn(Optional.empty());

    BusinessException exception = assertThrows(BusinessException.class,
        () -> alertService.detail(99L));
    assertEquals(ErrorCode.RESOURCE_NOT_FOUND, exception.getErrorCode());
  }

  @Test
  @DisplayName("详情：返回时间线并标记已读")
  void detailMarksRead() {
    when(alertRepository.findById(5L)).thenReturn(Optional.of(sample("dispatched")));
    when(alertRepository.findSteps(5L)).thenReturn(List.of(
        new AlertStepVO(1, "系统自动检测到环境超限", "2026-12-09 08:00", true),
        new AlertStepVO(2, "等待 王管理 处理反馈", null, false)));

    AlertVO detail = alertService.detail(5L);

    verify(alertRepository).markRead(5L);
    assertTrue(detail.read());
    assertEquals(2, detail.steps().size());
    assertEquals("dispatched", detail.status());
  }

  @Test
  @DisplayName("分页：返回的总数与页码透传正确")
  void listPagination() {
    when(alertRepository.count(null, null, null, null, null)).thenReturn(14L);
    when(alertRepository.find(null, null, null, null, null, 10, 10))
        .thenReturn(List.of(sample("unhandled")));

    PageVO<AlertVO> page = alertService.list(2, 10, null, null, null, null, null);

    assertEquals(14L, page.total());
    assertEquals(2, page.page());
    assertEquals(10, page.size());
    assertEquals(1, page.records().size());
  }

  /**
   * 构造测试用告警记录。
   */
  private AlertVO sample(String status) {
    return new AlertVO(5L, "AL-20261209-01", "urgent", "环境超限",
        "番茄棚温度超限", "棚内温度 38.5℃ 超过阈值 35℃", "温度传感器-01", "一号温室大棚",
        "2026-12-09 08:00", status, false, "", "", "", "38.5℃", "温度上限告警", List.of());
  }
}
