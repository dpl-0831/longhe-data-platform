package com.agrismart.platform.iot;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.exception.GlobalExceptionHandler;
import com.agrismart.platform.iot.controller.IotDeviceController;
import com.agrismart.platform.iot.service.IotDeviceService;
import com.agrismart.platform.iot.vo.DeviceCreateVO;
import com.agrismart.platform.iot.vo.DeviceListVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 设备管理接口 Web 层单元测试。
 *
 * <p>覆盖设备列表、新增成功与参数非法（名称超长、MAC 格式）、MAC 重复冲突
 * 与设备不存在等分支。</p>
 */
@WebMvcTest(controllers = IotDeviceController.class,
    properties = "agrismart.auth.enabled=false")
@Import(GlobalExceptionHandler.class)
class IotDeviceControllerTest {

  private static final MediaType JSON = MediaType.APPLICATION_JSON;

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private IotDeviceService deviceService;

  @Test
  @DisplayName("设备列表：HTTP 200，返回分页、状态统计与记录")
  void listSuccess() throws Exception {
    DeviceListVO vo = new DeviceListVO(6, 1, 10,
        new DeviceListVO.Stats(4, 1, 1),
        java.util.List.of(new DeviceListVO.Item(
            "DEV-1001", "一号大棚-温湿度传感器", "00:1A:2B:3C:4D:01", "环境传感器",
            "一号温室大棚", "online", "2026-10-05 00:00:00",
            new DeviceListVO.Latest(20.4, 73.5, "09:00:00"))));
    when(deviceService.list(1, 10, null, null)).thenReturn(vo);

    mockMvc.perform(get("/v1/iot/devices"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.total").value(6))
        .andExpect(jsonPath("$.data.stats.online").value(4))
        .andExpect(jsonPath("$.data.records[0].id").value("DEV-1001"))
        .andExpect(jsonPath("$.data.records[0].latest.temperature").value(20.4));
  }

  @Test
  @DisplayName("新增设备：HTTP 200，返回设备编号与离线状态")
  void createSuccess() throws Exception {
    when(deviceService.create(any()))
        .thenReturn(new DeviceCreateVO("DEV-1009", "offline", "2026-12-03 10:00:00"));

    mockMvc.perform(post("/v1/iot/devices")
            .contentType(JSON)
            .content("""
                {"name":"土壤pH检测仪","mac":"00:1A:2B:3C:4D:09",
                 "type":"环境传感器","greenhouse":"一号温室大棚"}
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.id").value("DEV-1009"))
        .andExpect(jsonPath("$.data.status").value("offline"));
  }

  @Test
  @DisplayName("新增设备：名称超过15字符，HTTP 422，code=42200")
  void createNameTooLong() throws Exception {
    mockMvc.perform(post("/v1/iot/devices")
            .contentType(JSON)
            .content("""
                {"name":"这是一个超过十五个字符的设备名称","mac":"00:1A:2B:3C:4D:09",
                 "type":"环境传感器","greenhouse":"一号温室大棚"}
                """))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("设备名称不能超过15个字符"));
  }

  @Test
  @DisplayName("新增设备：MAC 格式非法，HTTP 422，code=42200")
  void createInvalidMac() throws Exception {
    mockMvc.perform(post("/v1/iot/devices")
            .contentType(JSON)
            .content("""
                {"name":"土壤pH检测仪","mac":"00:1A:2B",
                 "type":"环境传感器","greenhouse":"一号温室大棚"}
                """))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("MAC 地址格式不正确"));
  }

  @Test
  @DisplayName("新增设备：MAC 重复，HTTP 409，code=40903")
  void createDuplicateMac() throws Exception {
    when(deviceService.create(any()))
        .thenThrow(new BusinessException(ErrorCode.DEVICE_MAC_EXISTS));

    mockMvc.perform(post("/v1/iot/devices")
            .contentType(JSON)
            .content("""
                {"name":"重复MAC设备","mac":"00:1A:2B:3C:4D:01",
                 "type":"环境传感器","greenhouse":"一号温室大棚"}
                """))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value(40903));
  }

  @Test
  @DisplayName("设备详情：设备不存在，HTTP 404，code=40401")
  void detailNotFound() throws Exception {
    when(deviceService.detail("DEV-9999"))
        .thenThrow(new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "设备不存在"));

    mockMvc.perform(get("/v1/iot/devices/DEV-9999"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value(40401))
        .andExpect(jsonPath("$.message").value("设备不存在"));
  }

  @Test
  @DisplayName("删除设备：HTTP 200，data 为 null")
  void deleteSuccess() throws Exception {
    mockMvc.perform(delete("/v1/iot/devices/DEV-1009"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data").doesNotExist());
  }
}
