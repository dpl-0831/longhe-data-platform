package com.agrismart.platform.common.auth;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import java.util.regex.Pattern;

/**
 * 接口角色鉴权规则。
 *
 * <p>接口设计报告在多处约定“仅超级管理员可修改”“仅园区主管/超级管理员可操作”。
 * 这里以纯静态方法集中描述规则，便于单元测试：
 * <ul>
 *   <li>认证与权限接口：所有已登录角色可用；</li>
 *   <li>系统管理：仅超级管理员；</li>
 *   <li>主管工作台：仅超级管理员与园区主管；</li>
 *   <li>设备与物联、视频监控的写操作：维修接单/完工允许农户，其余仅超级管理员与园区主管；</li>
 *   <li>生产农事的写操作：仅超级管理员与园区主管，工单完工打卡额外允许农户；</li>
 *   <li>告警消息中心：四类角色可读，认领额外允许农户，规则与处置写入仅超级管理员与园区主管；</li>
 *   <li>质量安全溯源与农资库存：四类角色可读，写入额外允许农户；</li>
 *   <li>/v1/public/**：免登录公开接口；</li>
 *   <li>其余查询接口：所有已登录角色。</li>
 * </ul>
 * 请求 URI 可能携带应用上下文路径 /api，匹配前统一去除。</p>
 */
public final class AuthorizationRules {

  public static final String ROLE_SUPER_ADMIN = "super_admin";
  public static final String ROLE_PARK_MANAGER = "park_manager";
  public static final String ROLE_FARMER = "farmer";
  public static final String ROLE_REGULATOR = "regulator";

  private static final String CONTEXT_PATH = "/api";

  private static final Pattern REPAIR_ACTION =
      Pattern.compile("^/v1/iot/repairs/\\d+/(accept|complete)$");

  private static final Pattern FARM_TASK_COMPLETE =
      Pattern.compile("^/v1/farm/tasks/\\d+/complete$");

  private static final Pattern ALERT_CLAIM =
      Pattern.compile("^/v1/alerts/\\d+/claim$");

  /** 免登录公开接口前缀：消费者扫码溯源 */
  private static final String PUBLIC_PREFIX = "/v1/public/";

  private AuthorizationRules() {
  }

  /**
   * 判断当前角色是否允许访问指定接口。
   *
   * @param method HTTP 方法
   * @param uri    请求 URI（可含 /api 上下文路径）
   * @param role   角色编码
   * @return true 表示允许
   */
  public static boolean isAllowed(String method, String uri, String role) {
    if ("OPTIONS".equalsIgnoreCase(method)) {
      return true;
    }

    String path = normalize(uri);
    if (path.startsWith(PUBLIC_PREFIX)) {
      return true;
    }
    if (role == null || role.isBlank()) {
      return false;
    }
    if (path.startsWith("/v1/auth/")) {
      return true;
    }
    if (ROLE_SUPER_ADMIN.equals(role)) {
      return true;
    }
    if (path.startsWith("/v1/system")) {
      return false;
    }
    if ("/v1/dashboard/manager".equals(path)) {
      return ROLE_PARK_MANAGER.equals(role);
    }

    boolean write = !"GET".equalsIgnoreCase(method) && !"HEAD".equalsIgnoreCase(method);
    if (write && (path.startsWith("/v1/iot") || path.startsWith("/v1/monitor"))) {
      if (REPAIR_ACTION.matcher(path).matches()) {
        return ROLE_PARK_MANAGER.equals(role) || ROLE_FARMER.equals(role);
      }
      return ROLE_PARK_MANAGER.equals(role);
    }
    if (write && path.startsWith("/v1/farm")) {
      if (FARM_TASK_COMPLETE.matcher(path).matches()) {
        return ROLE_PARK_MANAGER.equals(role) || ROLE_FARMER.equals(role);
      }
      return ROLE_PARK_MANAGER.equals(role);
    }
    if (write && path.startsWith("/v1/alerts/rules")) {
      return ROLE_PARK_MANAGER.equals(role);
    }
    if (write && path.startsWith("/v1/alerts")) {
      if (ALERT_CLAIM.matcher(path).matches()) {
        return true;
      }
      return ROLE_PARK_MANAGER.equals(role);
    }
    if (write && path.startsWith("/v1/trace")) {
      return ROLE_PARK_MANAGER.equals(role) || ROLE_FARMER.equals(role);
    }
    if (write && path.startsWith("/v1/inventory/materials")) {
      return ROLE_PARK_MANAGER.equals(role);
    }
    if (write && path.startsWith("/v1/inventory")) {
      return ROLE_PARK_MANAGER.equals(role) || ROLE_FARMER.equals(role);
    }
    return true;
  }

  /**
   * 校验角色访问权限，不满足时抛出 40300。
   *
   * @param method HTTP 方法
   * @param uri    请求 URI
   * @param role   角色编码
   * @throws BusinessException 无权限访问
   */
  public static void check(String method, String uri, String role) {
    if (!isAllowed(method, uri, role)) {
      throw new BusinessException(ErrorCode.FORBIDDEN);
    }
  }

  private static String normalize(String uri) {
    String path = uri == null ? "" : uri;
    if (path.startsWith(CONTEXT_PATH + "/")) {
      return path.substring(CONTEXT_PATH.length());
    }
    return path;
  }
}
