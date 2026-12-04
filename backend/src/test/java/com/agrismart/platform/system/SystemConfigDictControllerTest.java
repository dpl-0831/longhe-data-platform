package com.agrismart.platform.system;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agrismart.platform.common.exception.GlobalExceptionHandler;
import com.agrismart.platform.system.controller.SystemConfigController;
import com.agrismart.platform.system.controller.SystemDictController;
import com.agrismart.platform.system.controller.ThirdPartyController;
import com.agrismart.platform.system.service.SystemConfigService;
import com.agrismart.platform.system.service.SystemDictService;
import com.agrismart.platform.system.service.ThirdPartyService;
import com.agrismart.platform.system.vo.ConfigListVO;
import com.agrismart.platform.system.vo.ConfigVO;
import com.agrismart.platform.system.vo.DictListVO;
import com.agrismart.platform.system.vo.ThirdPartyListVO;
import com.agrismart.platform.system.vo.ThirdPartyTestVO;
import com.agrismart.platform.system.vo.ThirdPartyVO;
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
 * 系统参数、数据字典与第三方配置接口 Web 层单元测试。
 */
@WebMvcTest(controllers = {
    SystemConfigController.class, SystemDictController.class, ThirdPartyController.class},
    properties = "agrismart.auth.enabled=false")
@Import(GlobalExceptionHandler.class)
class SystemConfigDictControllerTest {

  private static final MediaType JSON = MediaType.APPLICATION_JSON;

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private SystemConfigService configService;

  @MockBean
  private SystemDictService dictService;

  @MockBean
  private ThirdPartyService thirdPartyService;

  @Test
  @DisplayName("系统参数列表：HTTP 200，返回参数记录")
  void configsSuccess() throws Exception {
    when(configService.list("设备")).thenReturn(new ConfigListVO(1, List.of(
        new ConfigVO("device.offline.minutes", "15", "设备离线阈值（分钟）",
            "2026-12-02 11:20:00"))));

    mockMvc.perform(get("/v1/system/configs").param("keyword", "设备"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.records[0].configKey").value("device.offline.minutes"));
  }

  @Test
  @DisplayName("系统参数修改：HTTP 200，返回修改后的值")
  void configUpdateSuccess() throws Exception {
    when(configService.update(any(), any(), any())).thenReturn(new ConfigVO(
        "device.offline.minutes", "15", "设备离线阈值调整为15分钟", "2026-12-04 11:20:00"));

    mockMvc.perform(put("/v1/system/configs/device.offline.minutes")
            .contentType(JSON)
            .content("{\"configValue\":\"15\",\"description\":\"设备离线阈值调整为15分钟\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.configValue").value("15"));
  }

  @Test
  @DisplayName("字典查询：HTTP 200，返回字典项")
  void dictSuccess() throws Exception {
    when(dictService.list("crop")).thenReturn(new DictListVO(1, List.of(
        new DictListVO.Dict("crop", "作物类型", "2026-12-04 09:00:00", List.of(
            new DictListVO.Item(1L, "水稻", "rice", 1, true))))));

    mockMvc.perform(get("/v1/system/dicts").param("type", "crop"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.records[0].type").value("crop"))
        .andExpect(jsonPath("$.data.records[0].items[0].value").value("rice"));
  }

  @Test
  @DisplayName("字典保存：HTTP 200，返回保存后的字典项")
  void dictSaveSuccess() throws Exception {
    when(dictService.save(any(), any(), any())).thenReturn(new DictListVO.Dict(
        "crop", "作物类型", "2026-12-04 09:10:00", List.of(
            new DictListVO.Item(1L, "水稻", "rice", 1, true),
            new DictListVO.Item(9L, "小麦", "wheat", 5, true))));

    mockMvc.perform(put("/v1/system/dicts/crop/items")
            .contentType(JSON)
            .content("""
                {"items":[{"id":1,"label":"水稻","value":"rice","sort":1,"enabled":true},
                          {"label":"小麦","value":"wheat","sort":5,"enabled":true}]}
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.items[1].value").value("wheat"));
  }

  @Test
  @DisplayName("第三方配置列表：HTTP 200，appSecret 为脱敏值")
  void thirdPartyListSuccess() throws Exception {
    when(thirdPartyService.list("高德", null)).thenReturn(new ThirdPartyListVO(1, List.of(
        new ThirdPartyVO(1, "高德地图", "map", "amap-key-2026", "amap********2026",
            "https://restapi.amap.com", true, "2026-12-03 14:25:00"))));

    mockMvc.perform(get("/v1/system/third-parties").param("keyword", "高德"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.records[0].appSecret").value("amap********2026"));
  }

  @Test
  @DisplayName("第三方配置测试连接：HTTP 200，返回延迟与结果")
  void thirdPartyTestSuccess() throws Exception {
    when(thirdPartyService.test(1L)).thenReturn(
        new ThirdPartyTestVO(1, true, 186, "连接成功", "2026-12-04 09:30:00"));

    mockMvc.perform(post("/v1/system/third-parties/1/test"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.success").value(true))
        .andExpect(jsonPath("$.data.latency").value(186));
  }
}
