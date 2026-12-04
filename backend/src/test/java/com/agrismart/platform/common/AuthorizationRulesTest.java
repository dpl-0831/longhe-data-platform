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
}
