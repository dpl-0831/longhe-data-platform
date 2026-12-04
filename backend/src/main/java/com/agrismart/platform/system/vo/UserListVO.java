package com.agrismart.platform.system.vo;

import java.util.List;

/**
 * 用户分页列表响应。
 *
 * <p>查询参数见接口设计报告 3.3（keyword、status）。</p>
 */
public record UserListVO(long total, int page, int size, List<UserVO> records) {
}
