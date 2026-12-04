package com.agrismart.platform.dashboard.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.dashboard.service.DashboardService;
import com.agrismart.platform.dashboard.vo.FarmerDashboardVO;
import com.agrismart.platform.dashboard.vo.ManagerDashboardVO;
import com.agrismart.platform.dashboard.vo.OverviewVO;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 工作台接口。
 *
 * <p>对应接口设计报告 5.4、5.7、5.8：工作台总览、园区主管首页与农户首页。
 * 最终路径为 /api/v1/dashboard/...（应用上下文路径 /api）。</p>
 */
@RestController
@RequestMapping("/v1/dashboard")
public class DashboardController {

  private final DashboardService dashboardService;

  public DashboardController(DashboardService dashboardService) {
    this.dashboardService = dashboardService;
  }

  /**
   * 工作台总览。
   *
   * @param parkId 园区 id，缺省为全园区
   * @param limit  最新告警条数，1-20，默认 4
   * @return 总览数据
   */
  @GetMapping("/overview")
  public ApiResponse<OverviewVO> overview(
      @RequestParam(required = false) Long parkId,
      @RequestParam(defaultValue = "4") @Min(1) @Max(20) int limit) {
    return ApiResponse.success(dashboardService.overview(parkId, limit));
  }

  /**
   * 园区主管首页。
   *
   * @param parkId 园区 id，缺省为全园区
   * @return 主管首页数据
   */
  @GetMapping("/manager")
  public ApiResponse<ManagerDashboardVO> manager(
      @RequestParam(required = false) Long parkId) {
    return ApiResponse.success(dashboardService.manager(parkId));
  }

  /**
   * 农户首页，按当前登录用户过滤。
   *
   * @param userId 鉴权拦截器写入的当前用户 id
   * @return 农户首页数据
   */
  @GetMapping("/farmer")
  public ApiResponse<FarmerDashboardVO> farmer(
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long userId) {
    return ApiResponse.success(dashboardService.farmer(userId == null ? 0L : userId));
  }
}
