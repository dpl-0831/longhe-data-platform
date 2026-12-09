package com.agrismart.platform.alert.vo;

/**
 * 告警处理时间线节点。
 *
 * <p>对应 alert_step：待办节点的 time 为 null，前端据此渲染未完成节点。</p>
 *
 * @param id   节点 id
 * @param text 节点文案
 * @param time 发生时间，待办节点为 null
 * @param done 是否已完成
 */
public record AlertStepVO(
    long id,
    String text,
    String time,
    boolean done
) {
}
