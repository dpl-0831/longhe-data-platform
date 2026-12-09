package com.agrismart.platform.trace.vo;

import java.util.List;

/**
 * 批次详情。
 *
 * <p>批次主数据附带检测记录、生长记录、溯源码与展示配置，供批次详情页一次取全。</p>
 *
 * @param batch     批次主数据
 * @param labTests  农残检测记录，按检测日期升序
 * @param records   生长记录，按日期升序
 * @param codes     溯源码，按生成时间升序
 * @param showItems 扫码页展示项，未配置为空数组
 */
public record BatchDetailVO(
    BatchVO batch,
    List<LabTestVO> labTests,
    List<TraceRecordVO> records,
    List<TraceCodeVO> codes,
    List<String> showItems
) {
}
