package com.agrismart.platform.system.vo;

import java.util.List;

/**
 * 角色列表响应。
 *
 * <p>对应接口设计报告 5.31：角色固定四类，fixed 表示内置不可删除。</p>
 */
public record RoleListVO(List<Item> records) {

  /**
   * 角色记录。
   *
   * @param id          角色 id
   * @param name        角色名称
   * @param description 角色说明
   * @param memberCount 成员数量
   * @param fixed       是否内置角色
   */
  public record Item(
      long id,
      String name,
      String description,
      long memberCount,
      boolean fixed
  ) {
  }
}
