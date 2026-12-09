package com.agrismart.platform.common;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrismart.platform.common.auth.AuthorizationRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 角色鉴权规则单元测试。
 *
 * <p>覆盖超级管理员全量放行、系统管理仅超级管理员、主管工作台角色限制、
 * 设备/监控写操作权限与维修接单/完工的农户白名单。</p>
 */
class AuthorizationRulesTest {

  @Test
  @DisplayName("超级管理员：系统管理与所有写操作均放行")
  void superAdminAllAllowed() {
    assertTrue(AuthorizationRules.isAllowed("GET", "/api/v1/system/users", "super_admin"));
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/system/users", "super_admin"));
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/iot/devices", "super_admin"));
  }

  @Test
  @DisplayName("系统管理：农户与监管人员均禁止访问")
  void systemForbiddenForNonAdmin() {
    assertFalse(AuthorizationRules.isAllowed("GET", "/api/v1/system/users", "farmer"));
    assertFalse(AuthorizationRules.isAllowed("GET", "/api/v1/system/logs", "regulator"));
    assertFalse(AuthorizationRules.isAllowed("POST", "/api/v1/system/roles", "park_manager"));
  }

  @Test
  @DisplayName("主管工作台：仅超级管理员与园区主管可访问")
  void managerDashboardRestricted() {
    assertTrue(AuthorizationRules.isAllowed("GET", "/api/v1/dashboard/manager", "park_manager"));
    assertTrue(AuthorizationRules.isAllowed("GET", "/api/v1/dashboard/manager", "super_admin"));
    assertFalse(AuthorizationRules.isAllowed("GET", "/api/v1/dashboard/manager", "farmer"));
    assertFalse(AuthorizationRules.isAllowed("GET", "/api/v1/dashboard/manager", "regulator"));
  }

  @Test
  @DisplayName("设备与物联：查询放行所有角色，写操作仅主管及以上")
  void iotWriteRestricted() {
    assertTrue(AuthorizationRules.isAllowed("GET", "/api/v1/iot/devices", "farmer"));
    assertFalse(AuthorizationRules.isAllowed("POST", "/api/v1/iot/devices", "farmer"));
    assertFalse(AuthorizationRules.isAllowed("POST", "/api/v1/iot/devices", "regulator"));
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/iot/devices", "park_manager"));
  }

  @Test
  @DisplayName("维修工单：接单与完工允许农户，派单与验收不允许")
  void repairActions() {
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/iot/repairs/3/accept", "farmer"));
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/iot/repairs/3/complete", "farmer"));
    assertFalse(AuthorizationRules.isAllowed("POST", "/api/v1/iot/repairs/3/assign", "farmer"));
    assertFalse(AuthorizationRules.isAllowed("POST", "/api/v1/iot/repairs/3/verify", "regulator"));
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/iot/repairs/3/assign", "park_manager"));
  }

  @Test
  @DisplayName("认证接口：所有已登录角色均可访问")
  void authEndpointsAllowed() {
    assertTrue(AuthorizationRules.isAllowed("GET", "/api/v1/auth/profile", "farmer"));
    assertTrue(AuthorizationRules.isAllowed("PUT", "/api/v1/auth/password", "regulator"));
  }

  @Test
  @DisplayName("无角色编码：一律拒绝")
  void blankRoleDenied() {
    assertFalse(AuthorizationRules.isAllowed("GET", "/api/v1/dashboard/farmer", ""));
    assertFalse(AuthorizationRules.isAllowed("GET", "/api/v1/dashboard/farmer", null));
  }

  @Test
  @DisplayName("公开扫码：免登录前缀放行，即使无角色")
  void publicTraceAllowedWithoutRole() {
    assertTrue(AuthorizationRules.isAllowed("GET", "/api/v1/public/trace/PC-20261201-001-0001", null));
    assertTrue(AuthorizationRules.isAllowed("GET", "/api/v1/public/trace/PC-20261201-001-0001", ""));
    // 公开前缀在角色判定之前放行，不区分方法（该前缀下实际仅注册 GET 接口）
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/public/trace/x", null));
    assertFalse(AuthorizationRules.isAllowed("GET", "/v1/publicx/trace/x", null));
  }

  @Test
  @DisplayName("告警处置：认领四类角色放行，派单/处理/归档仅主管")
  void alertActions() {
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/alerts/3/claim", "farmer"));
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/alerts/3/claim", "regulator"));
    assertFalse(AuthorizationRules.isAllowed("POST", "/api/v1/alerts/3/assign", "farmer"));
    assertFalse(AuthorizationRules.isAllowed("POST", "/api/v1/alerts/3/handle", "regulator"));
    assertFalse(AuthorizationRules.isAllowed("POST", "/api/v1/alerts/3/archive", "farmer"));
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/alerts/3/assign", "park_manager"));
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/alerts/3/archive", "super_admin"));
  }

  @Test
  @DisplayName("告警规则：写操作仅主管，查询四类角色可用")
  void alertRuleRestricted() {
    assertTrue(AuthorizationRules.isAllowed("GET", "/api/v1/alerts/rules", "farmer"));
    assertFalse(AuthorizationRules.isAllowed("POST", "/api/v1/alerts/rules", "farmer"));
    assertFalse(AuthorizationRules.isAllowed("PUT", "/api/v1/alerts/rules/1", "regulator"));
    assertFalse(AuthorizationRules.isAllowed("DELETE", "/api/v1/alerts/rules/1", "farmer"));
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/alerts/rules", "park_manager"));
    assertTrue(AuthorizationRules.isAllowed("DELETE", "/api/v1/alerts/rules/1", "super_admin"));
  }

  @Test
  @DisplayName("告警查询：统计与列表四类角色可用")
  void alertReadAllowed() {
    assertTrue(AuthorizationRules.isAllowed("GET", "/api/v1/alerts", "farmer"));
    assertTrue(AuthorizationRules.isAllowed("GET", "/api/v1/alerts/stats", "regulator"));
    assertTrue(AuthorizationRules.isAllowed("GET", "/api/v1/alerts/9", "farmer"));
  }

  @Test
  @DisplayName("质量安全溯源：写操作允许农户，监管人员禁止")
  void traceWriteAllowed() {
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/trace/batches", "farmer"));
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/trace/codes", "park_manager"));
    assertTrue(AuthorizationRules.isAllowed("PUT", "/api/v1/trace/config/PC-20261201-001", "farmer"));
    assertFalse(AuthorizationRules.isAllowed("POST", "/api/v1/trace/batches", "regulator"));
    assertTrue(AuthorizationRules.isAllowed("GET", "/api/v1/trace/batches", "regulator"));
  }

  @Test
  @DisplayName("农资库存：物料维护仅主管，出入库登记允许农户")
  void inventoryWriteAllowed() {
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/inventory/materials", "park_manager"));
    assertTrue(AuthorizationRules.isAllowed("PUT", "/api/v1/inventory/materials/1", "super_admin"));
    assertFalse(AuthorizationRules.isAllowed("POST", "/api/v1/inventory/materials", "farmer"));
    assertFalse(AuthorizationRules.isAllowed("PUT", "/api/v1/inventory/materials/1", "regulator"));
    assertTrue(AuthorizationRules.isAllowed("POST", "/api/v1/inventory/records", "farmer"));
    assertFalse(AuthorizationRules.isAllowed("POST", "/api/v1/inventory/records", "regulator"));
    assertTrue(AuthorizationRules.isAllowed("GET", "/api/v1/inventory/summary", "farmer"));
  }
}
