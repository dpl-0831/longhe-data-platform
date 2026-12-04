package com.agrismart.platform.system.vo;

import java.util.List;

/**
 * 用户信息响应。
 *
 * <p>对应接口设计报告 5.13、5.32：新增返回 createdAt，编辑返回 updatedAt。</p>
 */
public record UserVO(
    long id,
    String username,
    String name,
    String phone,
    List<String> roles,
    boolean enabled,
    String createdAt,
    String updatedAt
) {
}
