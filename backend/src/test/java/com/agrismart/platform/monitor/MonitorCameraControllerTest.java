package com.agrismart.platform.monitor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.exception.GlobalExceptionHandler;
import com.agrismart.platform.monitor.controller.MonitorCameraController;
import com.agrismart.platform.monitor.service.MonitorService;
import com.agrismart.platform.monitor.vo.CameraListVO;
import com.agrismart.platform.monitor.vo.PtzVO;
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
 * 摄像头监控接口 Web 层单元测试。
 *
 * <p>覆盖摄像头列表、云台控制成功、摄像头离线（40904）与速度越界（42200）。</p>
 */
@WebMvcTest(controllers = MonitorCameraController.class,
    properties = "agrismart.auth.enabled=false")
@Import(GlobalExceptionHandler.class)
class MonitorCameraControllerTest {

  private static final MediaType JSON = MediaType.APPLICATION_JSON;

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private MonitorService monitorService;

  @Test
  @DisplayName("摄像头列表：HTTP 200，返回分组、摄像头与统计")
  void camerasSuccess() throws Exception {
    when(monitorService.list("g1", null, null)).thenReturn(new CameraListVO(
        List.of(new CameraListVO.Group("g1", "1 号大棚")),
        List.of(new CameraListVO.Camera("c1", "东侧摄像头", true, "1 号大棚")),
        9, 7));

    mockMvc.perform(get("/v1/monitor/cameras").param("groupId", "g1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.groups[0].id").value("g1"))
        .andExpect(jsonPath("$.data.cameras[0].id").value("c1"))
        .andExpect(jsonPath("$.data.total").value(9))
        .andExpect(jsonPath("$.data.onlineCount").value(7));
  }

  @Test
  @DisplayName("云台控制：HTTP 200，返回执行结果")
  void ptzSuccess() throws Exception {
    when(monitorService.ptz(any(), any()))
        .thenReturn(new PtzVO("c1", "left", 4, "success", "2026-12-04 10:12:30"));

    mockMvc.perform(post("/v1/monitor/cameras/c1/ptz")
            .contentType(JSON)
            .content("{\"direction\":\"left\",\"speed\":4}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.cameraId").value("c1"))
        .andExpect(jsonPath("$.data.result").value("success"));
  }

  @Test
  @DisplayName("云台控制：速度 9 越界，HTTP 422，code=42200")
  void ptzSpeedOutOfRange() throws Exception {
    mockMvc.perform(post("/v1/monitor/cameras/c1/ptz")
            .contentType(JSON)
            .content("{\"direction\":\"left\",\"speed\":9}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("云台速度取值范围为1-8"));
  }

  @Test
  @DisplayName("云台控制：摄像头离线，HTTP 409，code=40904")
  void ptzCameraOffline() throws Exception {
    when(monitorService.ptz(any(), any()))
        .thenThrow(new BusinessException(ErrorCode.CAMERA_OFFLINE));

    mockMvc.perform(post("/v1/monitor/cameras/c8/ptz")
            .contentType(JSON)
            .content("{\"direction\":\"up\",\"speed\":2}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value(40904));
  }
}
