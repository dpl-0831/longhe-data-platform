package com.agrismart.platform.dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.agrismart.platform.dashboard.repository.DashboardRepository;
import com.agrismart.platform.dashboard.repository.DashboardRepository.AverageMetrics;
import com.agrismart.platform.dashboard.repository.DashboardRepository.ManagerAlertRow;
import com.agrismart.platform.dashboard.repository.DashboardRepository.ParcelRow;
import com.agrismart.platform.dashboard.repository.DashboardRepository.TaskProgressRow;
import com.agrismart.platform.dashboard.repository.DashboardRepository.TodayTaskRow;
import com.agrismart.platform.dashboard.service.DashboardService;
import com.agrismart.platform.dashboard.vo.FarmerDashboardVO;
import com.agrismart.platform.dashboard.vo.ManagerDashboardVO;
import com.agrismart.platform.dashboard.vo.OverviewVO;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 工作台业务服务单元测试。
 *
 * <p>验证空数据的零值兜底、状态编码转换与工单进度映射。</p>
 */
@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

  @Mock
  private DashboardRepository dashboardRepository;

  @InjectMocks
  private DashboardService dashboardService;

  @Test
  @DisplayName("总览空数据：KPI 与设备状态均为 0，列表为空")
  void overviewWithEmptyData() {
    when(dashboardRepository.findAverageMetrics(1L))
        .thenReturn(new AverageMetrics(null, null, null, null, null));
    when(dashboardRepository.countDevices(1L)).thenReturn(0L);
    when(dashboardRepository.countTodayAlerts(1L)).thenReturn(0L);
    when(dashboardRepository.countDevicesByStatus(1L)).thenReturn(Map.of());
    when(dashboardRepository.findHourlyTrend(1L)).thenReturn(List.of());
    when(dashboardRepository.findLatestAlerts(1L, 4)).thenReturn(List.of());

    OverviewVO overview = dashboardService.overview(1L, 4);

    assertEquals(0.0, overview.kpi().todayAvgTemp());
    assertEquals(0.0, overview.kpi().tempTrend());
    assertEquals(0.0, overview.kpi().soilHumidity());
    assertEquals(3, overview.deviceStatus().size());
    assertEquals(0L, overview.deviceStatus().get(0).value());
    assertTrue(overview.environmentTrend().hours().isEmpty());
    assertTrue(overview.latestAlerts().isEmpty());
  }

  @Test
  @DisplayName("主管首页：状态与进度映射正确")
  void managerMapping() {
    when(dashboardRepository.countDevicesByStatus(1L))
        .thenReturn(Map.of("online", 4L, "offline", 1L, "fault", 1L));
    when(dashboardRepository.countDevices(1L)).thenReturn(6L);
    when(dashboardRepository.countAlertsByStatus(1L, "unhandled")).thenReturn(3L);
    when(dashboardRepository.countParcels(1L)).thenReturn(3L);
    when(dashboardRepository.countWeekTasks(1L)).thenReturn(5L);
    when(dashboardRepository.findManagerAlerts(1L, 5)).thenReturn(List.of(
        new ManagerAlertRow(1L, "12-04 09:24", "一号温室大棚", "温度超标", "urgent")));
    when(dashboardRepository.findWeekTaskProgress(1L, 6)).thenReturn(List.of(
        new TaskProgressRow("番茄整枝", "pending"),
        new TaskProgressRow("黄瓜绑蔓", "in_progress"),
        new TaskProgressRow("滴灌巡检", "done")));

    ManagerDashboardVO manager = dashboardService.manager(1L);

    assertEquals(4L, manager.deviceOnline());
    assertEquals(6L, manager.deviceTotal());
    assertEquals(3L, manager.alertPending());
    assertEquals("紧急", manager.alerts().get(0).level());
    assertEquals(0, manager.taskProgress().get(0).pct());
    assertEquals(50, manager.taskProgress().get(1).pct());
    assertEquals(100, manager.taskProgress().get(2).pct());
  }

  @Test
  @DisplayName("农户首页：地块状态转换与按用户统计")
  void farmerMapping() {
    when(dashboardRepository.findParcelsByOwner(3L)).thenReturn(List.of(
        new ParcelRow("一号温室大棚", "番茄", "planting"),
        new ParcelRow("二号温室大棚", "黄瓜", "fallow")));
    when(dashboardRepository.findTodayTasks(3L)).thenReturn(List.of(
        new TodayTaskRow("GD-20261204-01", "番茄整枝", "一号温室大棚", "", "pending")));
    when(dashboardRepository.countParcelsByOwner(3L)).thenReturn(2L);
    when(dashboardRepository.countTasksByWorkerAndStatus(3L, "pending")).thenReturn(2L);
    when(dashboardRepository.countDoneTasksThisMonth(3L)).thenReturn(3L);
    when(dashboardRepository.countAlertsForOwner(3L)).thenReturn(2L);

    FarmerDashboardVO farmer = dashboardService.farmer(3L);

    assertEquals(2L, farmer.plotCount());
    assertEquals("生长中", farmer.parcels().get(0).status());
    assertEquals("休耕", farmer.parcels().get(1).status());
    assertEquals("GD-20261204-01", farmer.todayTasks().get(0).code());
    assertEquals(2L, farmer.alertCount());
  }
}
