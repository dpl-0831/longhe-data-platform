package com.agrismart.platform.trace.vo;

import java.util.List;

/**
 * 消费者扫码溯源结果。
 *
 * <p>对应 /v1/public/trace/{code} 的免登录返回：批次快照、生长记录、
 * 环境读数与检测结果，字段与扫码 H5 页面一致。</p>
 *
 * @param batchNo   批次号
 * @param product   产品（作物）
 * @param parcel    地块名称
 * @param park      园区名称
 * @param date      采收日期
 * @param grade     等级
 * @param records   生长记录
 * @param env       环境读数，无数据时为空数组
 * @param lab       最近一次检测结果，未检测时为 null
 * @param scanCount 该批次累计扫码次数
 */
public record PublicTraceVO(
    String batchNo,
    String product,
    String parcel,
    String park,
    String date,
    String grade,
    List<TraceRecordVO> records,
    List<EnvItem> env,
    LabTestVO lab,
    int scanCount
) {

  /**
   * 单项环境读数。
   *
   * @param label 指标名称
   * @param value 指标值（含单位）
   */
  public record EnvItem(String label, String value) {
  }
}
