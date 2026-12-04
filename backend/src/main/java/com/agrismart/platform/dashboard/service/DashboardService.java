package com.agrismart.platform.dashboard.service;

import com.agrismart.platform.dashboard.repository.DashboardRepository;
import com.agrismart.platform.dashboard.repository.DashboardRepository.AverageMetrics;
import com.agrismart.platform.dashboard.repository.DashboardRepository.ManagerAlertRow;
import com.agrismart.platform.dashboard.repository.DashboardRepository.ParcelRow;
import com.agrismart.platform.dashboard.repository.DashboardRepository.TaskProgressRow;
import com.agrismart.platform.dashboard.repository.DashboardRepository.TodayTaskRow;
import com.agrismart.platform.dashboard.repository.DashboardRepository.TrendRow;
import com.agrismart.platform.dashboard.vo.FarmerDashboardVO;
import com.agrismart.platform.dashboard.vo.ManagerDashboardVO;
import com.agrismart.platform.dashboard.vo.OverviewVO;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 工作台业务服务。
 *
 * <p>负责将数据库聚合结果装配为接口设计报告约定的响应结构：
 * 空数据返回 0 或空数组，状态与级别编码统一转换为中文文案。</p>
 */
@Service
public class DashboardService {

  private static final Logger log = LoggerFactory.getLogger(DashboardService.class);

  private static final int TREND_ALERT_LIMIT = 5;
  private static final int TASK_PROGRESS_LIMIT = 6;

  private final DashboardRepository dashboardRepository;

  public DashboardService(DashboardRepository dashboardRepository) {
    this.dashboardRepository = dashboardRepository;
  }

  /**
   * 工作台总览。
   *
   * @param parkId 园区 id，可为空
   * @param limit  最新告警条数
   * @return 总览数据
   */
  public OverviewVO overview(Long parkId, int limit) {
    AverageMetrics metrics = dashboardRepository.findAverageMetrics(parkId);
    double todayTemp = round1(metrics.todayAvgTemp());
    double previousTemp = round1(metrics.previousAvgTemp());
    double todayHumidity = round1(metrics.todayAvgHumidity());
    double previousHumidity = round1(metrics.previousAvgHumidity());

    OverviewVO.Kpi kpi = new OverviewVO.Kpi(
        todayTemp,
        round1(todayTemp - previousTemp),
        round1(metrics.todaySoilMoisture()),
        round1(todayHumidity - previousHumidity),
        dashboardRepository.countDevices(parkId),
        dashboardRepository.countTodayAlerts(parkId)
    );

    Map<String, Long> statusCounts = dashboardRepository.countDevicesByStatus(parkId);
    List<OverviewVO.DeviceStatusItem> deviceStatus = List.of(
        new OverviewVO.DeviceStatusItem("在线", statusCounts.getOrDefault("online", 0L)),
        new OverviewVO.DeviceStatusItem("离线", statusCounts.getOrDefault("offline", 0L)),
        new OverviewVO.DeviceStatusItem("告警", statusCounts.getOrDefault("fault", 0L))
    );

    List<TrendRow> trendRows = dashboardRepository.findHourlyTrend(parkId);
    OverviewVO.EnvironmentTrend environmentTrend = new OverviewVO.EnvironmentTrend(
        trendRows.stream().map(TrendRow::hour).toList(),
        trendRows.stream().map(row -> round1(row.temperature())).toList(),
        trendRows.stream().map(row -> round1(row.humidity())).toList()
    );

    List<OverviewVO.AlertItem> latestAlerts = dashboardRepository
        .findLatestAlerts(parkId, limit)
        .stream()
        .map(row -> new OverviewVO.AlertItem(
            row.id(), row.title(), row.content(), row.time(),
            levelText(row.level()), alertStatusText(row.status())))
        .toList();

    log.info("工作台总览查询完成 parkId={} limit={} alerts={}", parkId, limit, latestAlerts.size());
    return new OverviewVO(kpi, deviceStatus, environmentTrend, latestAlerts);
  }

  /**
   * 园区主管首页。
   *
   * @param parkId 园区 id，可为空
   * @return 主管首页数据
   */
  public ManagerDashboardVO manager(Long parkId) {
    Map<String, Long> statusCounts = dashboardRepository.countDevicesByStatus(parkId);

    List<ManagerDashboardVO.AlertItem> alerts = dashboardRepository
        .findManagerAlerts(parkId, TREND_ALERT_LIMIT)
        .stream()
        .map(row -> new ManagerDashboardVO.AlertItem(
            row.id(), row.time(), row.target(), row.content(), levelText(row.level())))
        .toList();

    List<ManagerDashboardVO.TaskProgressItem> taskProgress = dashboardRepository
        .findWeekTaskProgress(parkId, TASK_PROGRESS_LIMIT)
        .stream()
        .map(row -> new ManagerDashboardVO.TaskProgressItem(
            row.name(), taskProgressPct(row.status())))
        .toList();

    ManagerDashboardVO result = new ManagerDashboardVO(
        statusCounts.getOrDefault("online", 0L),
        dashboardRepository.countDevices(parkId),
        dashboardRepository.countAlertsByStatus(parkId, "unhandled"),
        dashboardRepository.countParcels(parkId),
        dashboardRepository.countWeekTasks(parkId),
        alerts,
        taskProgress
    );
    log.info("主管首页查询完成 parkId={} alerts={} tasks={}", parkId, alerts.size(), taskProgress.size());
    return result;
  }

  /**
   * 农户首页（按当前登录用户过滤）。
   *
   * @param userId 当前登录用户 id
   * @return 农户首页数据
   */
  public FarmerDashboardVO farmer(long userId) {
    List<FarmerDashboardVO.ParcelItem> parcels = dashboardRepository
        .findParcelsByOwner(userId)
        .stream()
        .map(row -> new FarmerDashboardVO.ParcelItem(
            row.name(), row.crop(), parcelStatusText(row.status())))
        .toList();

    List<FarmerDashboardVO.TodayTaskItem> todayTasks = dashboardRepository
        .findTodayTasks(userId)
        .stream()
        .map(row -> new FarmerDashboardVO.TodayTaskItem(
            row.code(), row.name(), row.parcel(), row.time(), row.status()))
        .toList();

    FarmerDashboardVO result = new FarmerDashboardVO(
        dashboardRepository.countParcelsByOwner(userId),
        dashboardRepository.countTasksByWorkerAndStatus(userId, "pending"),
        dashboardRepository.countDoneTasksThisMonth(userId),
        dashboardRepository.countAlertsForOwner(userId),
        parcels,
        todayTasks
    );
    log.info("农户首页查询完成 userId={} parcels={} todayTasks={}",
        userId, parcels.size(), todayTasks.size());
    return result;
  }

  private double round1(Double value) {
    if (value == null) {
      return 0.0;
    }
    return Math.round(value * 10.0) / 10.0;
  }

  private String levelText(String level) {
    if (level == null) {
      return "";
    }
    return switch (level) {
      case "urgent" -> "紧急";
      case "serious" -> "重要";
      case "info" -> "一般";
      default -> level;
    };
  }

  private String alertStatusText(String status) {
    if (status == null) {
      return "";
    }
    return switch (status) {
      case "unhandled" -> "未处理";
      case "dispatched" -> "已派发";
      case "processing" -> "处理中";
      case "archived" -> "已归档";
      default -> status;
    };
  }

  private String parcelStatusText(String status) {
    if (status == null) {
      return "";
    }
    return switch (status) {
      case "planting" -> "生长中";
      case "fallow" -> "休耕";
      case "idle" -> "闲置";
      default -> status;
    };
  }

  private int taskProgressPct(String status) {
    if (status == null) {
      return 0;
    }
    return switch (status) {
      case "done" -> 100;
      case "in_progress" -> 50;
      default -> 0;
    };
  }
}
