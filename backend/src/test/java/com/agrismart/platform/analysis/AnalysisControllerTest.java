package com.agrismart.platform.analysis;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agrismart.platform.analysis.controller.AnalysisController;
import com.agrismart.platform.analysis.service.AnalysisService;
import com.agrismart.platform.analysis.vo.EnvironmentAnalysisVO;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.exception.GlobalExceptionHandler;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 环境趋势分析接口 Web 层单元测试。
 *
 * <p>覆盖正常查询、日期格式错误（42200）、日期区间非法（42201）
 * 与粒度参数非法（42200）。</p>
 */
@WebMvcTest(controllers = AnalysisController.class,
    properties = "agrismart.auth.enabled=false")
@Import(GlobalExceptionHandler.class)
class AnalysisControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private AnalysisService analysisService;

  @Test
  @DisplayName("环境分析：HTTP 200，code=0，返回时间轴与统计")
  void environmentSuccess() throws Exception {
    EnvironmentAnalysisVO vo = new EnvironmentAnalysisVO(
        "一号温室大棚",
        List.of("00:00", "01:00"),
        List.of(20.0, 21.0),
        List.of(72.0, 70.0),
        List.of(0, 0),
        List.of(560, 570),
        new EnvironmentAnalysisVO.Stats(
            new EnvironmentAnalysisVO.StatPoint(21.0, "01:00"),
            new EnvironmentAnalysisVO.StatPoint(70.0, "01:00"),
            20.5, 71.0, 0, 565),
        19.8, 73.2);
    when(analysisService.analyze(any(), any(), any(), any(), any())).thenReturn(vo);

    mockMvc.perform(get("/v1/analysis/environment")
            .param("plot", "一号温室大棚")
            .param("startDate", "2026-12-01")
            .param("endDate", "2026-12-01")
            .param("granularity", "hour"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.plot").value("一号温室大棚"))
        .andExpect(jsonPath("$.data.timeAxis[0]").value("00:00"))
        .andExpect(jsonPath("$.data.stats.maxTemperature.value").value(21.0))
        .andExpect(jsonPath("$.data.stats.avgLight").value(0))
        .andExpect(jsonPath("$.data.prevAvgTemperature").value(19.8));
  }

  @Test
  @DisplayName("日期格式错误：HTTP 422，code=42200")
  void environmentInvalidDateFormat() throws Exception {
    mockMvc.perform(get("/v1/analysis/environment")
            .param("startDate", "2026/12/01")
            .param("endDate", "2026-12-02"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200));
  }

  @Test
  @DisplayName("日期区间非法：HTTP 422，code=42201")
  void environmentInvalidRange() throws Exception {
    when(analysisService.analyze(any(), any(), any(), any(), any()))
        .thenThrow(new BusinessException(ErrorCode.EXPORT_PARAM_INVALID, "查询跨度不能超过30天"));

    mockMvc.perform(get("/v1/analysis/environment")
            .param("startDate", "2026-01-01")
            .param("endDate", "2026-03-01"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42201));
  }

  @Test
  @DisplayName("粒度非法：HTTP 422，code=42200")
  void environmentInvalidGranularity() throws Exception {
    when(analysisService.analyze(any(), any(), any(), any(), any()))
        .thenThrow(new BusinessException(ErrorCode.VALIDATION_FAILED,
            "granularity 仅支持 hour 或 day"));

    mockMvc.perform(get("/v1/analysis/environment")
            .param("days", "7")
            .param("granularity", "minute"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200));
  }
}
