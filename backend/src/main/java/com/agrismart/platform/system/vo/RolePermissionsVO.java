package com.agrismart.platform.system.vo;

import java.util.List;

/**
 * 角色权限保存响应。
 *
 * <p>对应接口设计报告 5.14。</p>
 */
public record RolePermissionsVO(
    long roleId,
    String roleName,
    List<String> perms,
    String updatedAt
) {
}
