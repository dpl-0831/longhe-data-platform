package com.agrismart.platform.farm.vo;

import java.util.List;

/**
 * 通用分页响应。
 *
 * <p>生产农事模块各地块、计划、工单、员工、台账列表统一使用该结构，
 * 字段口径与设备列表保持一致：total/page/size/records。</p>
 *
 * @param total   总条数
 * @param page    当前页码
 * @param size    每页条数
 * @param records 当前页记录
 * @param <T>     记录类型
 */
public record PageVO<T>(
    long total,
    int page,
    int size,
    List<T> records
) {
}
