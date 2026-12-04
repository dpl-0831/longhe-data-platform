package com.agrismart.platform.monitor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.monitor.dto.PtzRequest;
import com.agrismart.platform.monitor.repository.MonitorRepository;
import com.agrismart.platform.monitor.repository.MonitorRepository.CameraRow;
import com.agrismart.platform.monitor.service.MonitorService;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 摄像头监控业务服务单元测试。
 *
 * <p>覆盖摄像头不存在、离线云台控制（40904）与正常云台控制。</p>
 */
@ExtendWith(MockitoExtension.class)
class MonitorServiceTest {

  @Mock
  private MonitorRepository monitorRepository;

  @InjectMocks
  private MonitorService monitorService;

  @Test
  @DisplayName("云台控制：摄像头不存在，返回 40401")
  void ptzNotFound() {
    when(monitorRepository.findById(99)).thenReturn(Optional.empty());

    BusinessException exception = assertThrows(BusinessException.class,
        () -> monitorService.ptz("c99", new PtzRequest("left", 4)));
    assertEquals(ErrorCode.RESOURCE_NOT_FOUND, exception.getErrorCode());
  }

  @Test
  @DisplayName("云台控制：摄像头离线，返回 40904")
  void ptzOffline() {
    when(monitorRepository.findById(8)).thenReturn(Optional.of(
        new CameraRow(8, "南侧摄像头", false, "2 号大棚")));

    BusinessException exception = assertThrows(BusinessException.class,
        () -> monitorService.ptz("c8", new PtzRequest("up", 2)));
    assertEquals(ErrorCode.CAMERA_OFFLINE, exception.getErrorCode());
  }

  @Test
  @DisplayName("云台控制：在线摄像头返回 success")
  void ptzSuccess() {
    when(monitorRepository.findById(1)).thenReturn(Optional.of(
        new CameraRow(1, "东侧摄像头", true, "1 号大棚")));

    var result = monitorService.ptz("c1", new PtzRequest("left", 4));

    assertEquals("c1", result.cameraId());
    assertEquals("left", result.direction());
    assertEquals(4, result.speed());
    assertEquals("success", result.result());
  }

  @Test
  @DisplayName("摄像头列表：分组标识非法，返回 42200")
  void listInvalidGroupId() {
    BusinessException exception = assertThrows(BusinessException.class,
        () -> monitorService.list("abc", null, null));
    assertEquals(ErrorCode.VALIDATION_FAILED, exception.getErrorCode());
  }
}
