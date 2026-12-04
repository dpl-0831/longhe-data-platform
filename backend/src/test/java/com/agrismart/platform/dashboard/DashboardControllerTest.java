package com.agrismart.platform.dashboard;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.common.exception.GlobalExceptionHandler;
import com.agrismart.platform.dashboard.controller.DashboardController;
import com.agrismart.platform.dashboard.service.DashboardService;
import com.agrismart.platform.dashboard.vo.FarmerDashboardVO;
import com.agrismart.platform.dashboard.vo.ManagerDashboardVO;
import com.agrismart.platform.dashboard.vo.OverviewVO;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 工作台接口 Web 层单元测试。
 *
 * <p>覆盖工作台总览、主管首页、农户首页的正常响应与 limit 参数非法场景；
 * 通过 agrismart.auth.enabled=false 关闭令牌拦截器，聚焦控制器行为。</p>
 */
@WebMvcTest(controllers = DashboardController.class,
    properties = "agrismart.auth.enabled=false")
@Import(GlobalExceptionHandler.class)
class DashboardControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private DashboardService dashboardService;

  @Test
  @DisplayName("工作台总览：HTTP 200，code=0，返回 KPI/设备状态/趋势/告警")
  void overviewSuccess() throws Exception {
    OverviewVO overview = new OverviewVO(
        new OverviewVO.Kpi(26.5, 2.1, 65.0, -3.4, 6, 4),
        List.of(
            new OverviewVO.DeviceStatusItem("在线", 4),
            new OverviewVO.DeviceStatusItem("离线", 1),
            new OverviewVO.DeviceStatusItem("告警", 1)),
        new OverviewVO.EnvironmentTrend(
            List.of("09:00", "10:00"), List.of(21.2, 22.6), List.of(70.0, 68.5)),
        List.of(new OverviewVO.AlertItem(
            1L, "一号温室大棚温度超标", "棚内温度 36.5℃ 超阈值", "09:24", "紧急", "未处理")));
    when(dashboardService.overview(1L, 4)).thenReturn(overview);

    mockMvc.perform(get("/v1/dashboard/overview").param("parkId", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.kpi.todayAvgTemp").value(26.5))
        .andExpect(jsonPath("$.data.kpi.deviceTotal").value(6))
        .andExpect(jsonPath("$.data.deviceStatus[0].status").value("在线"))
        .andExpect(jsonPath("$.data.deviceStatus[2].value").value(1))
        .andExpect(jsonPath("$.data.environmentTrend.hours[0]").value("09:00"))
        .andExpect(jsonPath("$.data.latestAlerts[0].level").value("紧急"))
        .andExpect(jsonPath("$.data.latestAlerts[0].time").value("09:24"));
  }

  @Test
  @DisplayName("工作台总览：limit=0 参数非法，HTTP 422，code=42200")
  void overviewInvalidLimit() throws Exception {
    mockMvc.perform(get("/v1/dashboard/overview")
            .param("parkId", "1")
            .param("limit", "0"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200));
  }

  @Test
  @DisplayName("主管首页：HTTP 200，code=0，返回设备/告警/工单进度")
  void managerSuccess() throws Exception {
    ManagerDashboardVO manager = new ManagerDashboardVO(
        4, 6, 3, 3, 5,
        List.of(new ManagerDashboardVO.AlertItem(
            1L, "12-04 09:24", "一号温室大棚", "棚内温度 36.5℃ 超阈值", "紧急")),
        List.of(
            new ManagerDashboardVO.TaskProgressItem("番茄整枝", 0),
            new ManagerDashboardVO.TaskProgressItem("黄瓜绑蔓", 50),
            new ManagerDashboardVO.TaskProgressItem("滴灌巡检", 100)));
    when(dashboardService.manager(1L)).thenReturn(manager);

    mockMvc.perform(get("/v1/dashboard/manager").param("parkId", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.deviceOnline").value(4))
        .andExpect(jsonPath("$.data.alertPending").value(3))
        .andExpect(jsonPath("$.data.taskProgress[1].pct").value(50))
        .andExpect(jsonPath("$.data.alerts[0].target").value("一号温室大棚"));
  }

  @Test
  @DisplayName("农户首页：HTTP 200，按登录用户 id 查询")
  void farmerSuccess() throws Exception {
    FarmerDashboardVO farmer = new FarmerDashboardVO(
        2, 2, 3, 2,
        List.of(new FarmerDashboardVO.ParcelItem("一号温室大棚", "番茄", "生长中")),
        List.of(new FarmerDashboardVO.TodayTaskItem(
            "GD-20261204-01", "番茄整枝", "一号温室大棚", "", "pending")));
    when(dashboardService.farmer(3L)).thenReturn(farmer);

    mockMvc.perform(get("/v1/dashboard/farmer")
            .requestAttr(AuthInterceptor.ATTR_USER_ID, 3L))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.plotCount").value(2))
        .andExpect(jsonPath("$.data.parcels[0].status").value("生长中"))
        .andExpect(jsonPath("$.data.todayTasks[0].code").value("GD-20261204-01"));

    verify(dashboardService).farmer(3L);
  }
}
