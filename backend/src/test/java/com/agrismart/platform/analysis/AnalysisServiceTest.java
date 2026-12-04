package com.agrismart.platform.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

import com.agrismart.platform.analysis.repository.AnalysisRepository;
import com.agrismart.platform.analysis.repository.AnalysisRepository.Averages;
import com.agrismart.platform.analysis.repository.AnalysisRepository.BucketRow;
import com.agrismart.platform.analysis.service.AnalysisService;
import com.agrismart.platform.analysis.vo.EnvironmentAnalysisVO;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 环境趋势分析业务服务单元测试。
 *
 * <p>覆盖时间轴补齐、统计计算与参数组合校验（42200/42201）。</p>
 */
@ExtendWith(MockitoExtension.class)
class AnalysisServiceTest {

  @Mock
  private AnalysisRepository analysisRepository;

  @InjectMocks
  private AnalysisService analysisService;

  @Test
  @DisplayName("按小时分析：补齐 24 个刻度并计算极值与均值")
  void analyzeHourly() {
    LocalDate start = LocalDate.of(2026, 12, 1);
    LocalDate end = LocalDate.of(2026, 12, 1);
    when(analysisRepository.findBuckets("一号温室大棚", start.atStartOfDay(),
        start.plusDays(1).atStartOfDay(), "hour")).thenReturn(List.of(
        new BucketRow("2026-12-01 00", 20.0, 72.0, 0.0, 560.0),
        new BucketRow("2026-12-01 01", 21.0, 68.0, 0.0, 570.0)));
    when(analysisRepository.findAverages(eq("一号温室大棚"), any(), any()))
        .thenReturn(new Averages(20.5, 70.0, 0.0, 565.0))
        .thenReturn(new Averages(19.8, 73.2, 0.0, 550.0));

    EnvironmentAnalysisVO result = analysisService.analyze(
        "一号温室大棚", start, end, null, "hour");

    assertEquals(24, result.timeAxis().size());
    assertEquals("00:00", result.timeAxis().get(0));
    assertEquals("23:00", result.timeAxis().get(23));
    assertEquals(20.0, result.temperature().get(0));
    assertEquals(21.0, result.temperature().get(1));
    assertNull(result.temperature().get(2));
    assertEquals(21.0, result.stats().maxTemperature().value());
    assertEquals("01:00", result.stats().maxTemperature().time());
    assertEquals(68.0, result.stats().minHumidity().value());
    assertEquals(565, result.stats().avgCo2());
    assertEquals(19.8, result.prevAvgTemperature());
    assertEquals(73.2, result.prevAvgHumidity());
  }

  @Test
  @DisplayName("按最近 7 天分析：时间窗口为今日往前 6 天")
  void analyzeLastDays() {
    LocalDate today = LocalDate.now();
    when(analysisRepository.findBuckets(isNull(), eq(today.minusDays(6).atStartOfDay()),
        eq(today.plusDays(1).atStartOfDay()), eq("day"))).thenReturn(List.of());
    when(analysisRepository.findAverages(isNull(), any(), any()))
        .thenReturn(new Averages(null, null, null, null));

    EnvironmentAnalysisVO result = analysisService.analyze(null, null, null, 7, "day");

    assertEquals(7, result.timeAxis().size());
    assertEquals("", result.plot());
    assertNull(result.stats().maxTemperature().value());
  }

  @Test
  @DisplayName("参数非法：days 与日期同时传入，code=42200")
  void daysAndDatesConflict() {
    assertErrorCode(ErrorCode.VALIDATION_FAILED,
        () -> analysisService.analyze(null, LocalDate.of(2026, 12, 1), null, 7, "hour"));
  }

  @Test
  @DisplayName("日期倒置：code=42201")
  void startAfterEnd() {
    assertErrorCode(ErrorCode.EXPORT_PARAM_INVALID,
        () -> analysisService.analyze(null,
            LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 1), null, "hour"));
  }

  @Test
  @DisplayName("跨度超过 30 天：code=42201")
  void spanTooLarge() {
    assertErrorCode(ErrorCode.EXPORT_PARAM_INVALID,
        () -> analysisService.analyze(null,
            LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 1), null, "day"));
  }

  @Test
  @DisplayName("粒度非法：code=42200")
  void invalidGranularity() {
    assertErrorCode(ErrorCode.VALIDATION_FAILED,
        () -> analysisService.analyze(null, null, null, 7, "minute"));
  }

  private void assertErrorCode(ErrorCode expected, Runnable action) {
    BusinessException exception = assertThrows(BusinessException.class, action::run);
    assertEquals(expected, exception.getErrorCode());
  }
}
