package com.agrismart.platform.alert.vo;

import java.util.List;

/**
 * 告警记录。
 *
 * <p>列表接口返回时 steps 为空数组，详情接口返回完整处理时间线；
 * 字段口径与告警页面 mock 数据保持一致，便于前端直接替换数据源。</p>
 *
 * @param id            告警 id
 * @param code          告警编号 AL-xxxxxx-NN
 * @param level         等级 info/serious/urgent
 * @param type          类型（环境超限/设备离线/库存不足…）
 * @param title         标题
 * @param content       描述
 * @param device        关联设备名称，无关联为空串
 * @param parcel        关联地块名称，无关联为空串
 * @param time          发生时间（yyyy-MM-dd HH:mm）
 * @param status        状态 unhandled/dispatched/processing/archived
 * @param read          是否已读
 * @param claimBy       认领人姓名，未认领为空串
 * @param opinion       处理意见，未填写为空串
 * @param result        处理结果，未填写为空串
 * @param abnormalValue 异常数值描述，未填写为空串
 * @param rule          命中规则名称，无规则为空串
 * @param steps         处理流转时间线，列表接口为空数组
 */
public record AlertVO(
    long id,
    String code,
    String level,
    String type,
    String title,
    String content,
    String device,
    String parcel,
    String time,
    String status,
    boolean read,
    String claimBy,
    String opinion,
    String result,
    String abnormalValue,
    String rule,
    List<AlertStepVO> steps
) {
}
