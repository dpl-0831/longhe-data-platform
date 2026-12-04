package com.agrismart.platform.system.vo;

import java.util.List;

/**
 * 字典列表响应。
 *
 * <p>对应接口设计报告 5.16：返回字典分类标识、更新时间与字典项。</p>
 */
public record DictListVO(long total, List<Dict> records) {

  /**
   * 字典分类。
   *
   * @param type      分类标识
   * @param typeName  分类名称
   * @param updatedAt 更新时间
   * @param items     字典项
   */
  public record Dict(String type, String typeName, String updatedAt, List<Item> items) {
  }

  /**
   * 字典项。
   *
   * @param id      字典项 id
   * @param label   展示文案
   * @param value   存储值
   * @param sort    排序号
   * @param enabled 是否启用
   */
  public record Item(Long id, String label, String value, int sort, boolean enabled) {
  }
}
