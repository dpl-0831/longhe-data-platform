package com.agrismart.platform.inventory.vo;

import java.util.List;
import java.util.Map;

/**
 * 库存汇总与预警。
 *
 * <p>供工作台农资卡片使用：物料总数、库存总量、低库存清单与按分类汇总。</p>
 *
 * @param totalMaterials  物料种类数
 * @param totalStock      库存总量（按各自单位累计，仅供趋势参考）
 * @param lowStockCount   低库存物料数
 * @param lowStock        低库存物料清单
 * @param stockByCategory 按分类库存合计
 */
public record SummaryVO(
    long totalMaterials,
    double totalStock,
    long lowStockCount,
    List<MaterialVO> lowStock,
    Map<String, Double> stockByCategory
) {
}
