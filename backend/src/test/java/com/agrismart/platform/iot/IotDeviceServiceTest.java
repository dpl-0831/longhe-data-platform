package com.agrismart.platform.iot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.iot.dto.DeviceCreateRequest;
import com.agrismart.platform.iot.repository.IotDeviceRepository;
import com.agrismart.platform.iot.service.IotDeviceService;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 设备业务服务单元测试。
 *
 * <p>覆盖设备类型校验、MAC 唯一性冲突、所属大棚不存在与状态参数非法分支。</p>
 */
@ExtendWith(MockitoExtension.class)
class IotDeviceServiceTest {

  @Mock
  private IotDeviceRepository deviceRepository;

  @InjectMocks
  private IotDeviceService deviceService;

  @Test
  @DisplayName("新增设备：类型不在允许枚举内，返回 42200")
  void createInvalidType() {
    DeviceCreateRequest request = new DeviceCreateRequest(
        "土壤pH检测仪", "00:1A:2B:3C:4D:09", "摄像头", "一号温室大棚");

    BusinessException exception = assertThrows(BusinessException.class,
        () -> deviceService.create(request));
    assertEquals(ErrorCode.VALIDATION_FAILED, exception.getErrorCode());
  }

  @Test
  @DisplayName("新增设备：MAC 已存在，返回 40903")
  void createDuplicateMac() {
    DeviceCreateRequest request = new DeviceCreateRequest(
        "土壤pH检测仪", "00:1A:2B:3C:4D:01", "环境传感器", "一号温室大棚");
    when(deviceRepository.existsMac("00:1A:2B:3C:4D:01", null)).thenReturn(true);

    BusinessException exception = assertThrows(BusinessException.class,
        () -> deviceService.create(request));
    assertEquals(ErrorCode.DEVICE_MAC_EXISTS, exception.getErrorCode());
  }

  @Test
  @DisplayName("新增设备：所属大棚不存在，返回 42200")
  void createParcelMissing() {
    DeviceCreateRequest request = new DeviceCreateRequest(
        "土壤pH检测仪", "00:1A:2B:3C:4D:09", "环境传感器", "不存在的大棚");
    when(deviceRepository.existsMac("00:1A:2B:3C:4D:09", null)).thenReturn(false);
    when(deviceRepository.findParcelByName("不存在的大棚")).thenReturn(Optional.empty());

    BusinessException exception = assertThrows(BusinessException.class,
        () -> deviceService.create(request));
    assertEquals(ErrorCode.VALIDATION_FAILED, exception.getErrorCode());
  }

  @Test
  @DisplayName("设备列表：状态参数非法，返回 42200")
  void listInvalidStatus() {
    BusinessException exception = assertThrows(BusinessException.class,
        () -> deviceService.list(1, 10, "unknown", null));
    assertEquals(ErrorCode.VALIDATION_FAILED, exception.getErrorCode());
  }

  @Test
  @DisplayName("删除设备：存在未完成工单，返回 40907")
  void deleteWithUnfinishedRepair() {
    when(deviceRepository.findByCode("DEV-1001")).thenReturn(Optional.of(
        new IotDeviceRepository.DeviceRow(1L, "DEV-1001", "温湿度传感器",
            "00:1A:2B:3C:4D:01", "环境传感器", 1L, "一号温室大棚", 1L, "online",
            java.time.LocalDateTime.now(), java.time.LocalDateTime.now())));
    when(deviceRepository.countUnfinishedRepairs(1L)).thenReturn(1L);

    BusinessException exception = assertThrows(BusinessException.class,
        () -> deviceService.delete("DEV-1001"));
    assertEquals(ErrorCode.TASK_STATUS_INVALID, exception.getErrorCode());
  }
}
