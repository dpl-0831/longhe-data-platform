package com.agrismart.platform.system.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 字典项保存请求。
 *
 * <p>对应接口设计报告 5.16：items 为字典项数组，id 为空表示新增。</p>
 */
public record DictItemsRequest(
    @NotNull(message = "字典项不能为空")
    List<@Valid Item> items
) {

  /**
   * 字典项。
   *
   * @param id      字典项 id，新增时为空
   * @param label   展示文案
   * @param value   存储值
   * @param sort    排序号
   * @param enabled 是否启用
   */
  public record Item(
      Long id,

      @NotBlank(message = "字典项名称不能为空")
      String label,

      @NotBlank(message = "字典项值不能为空")
      String value,

      Integer sort,
      Boolean enabled
  ) {
  }
}
