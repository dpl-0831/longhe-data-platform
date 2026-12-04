package com.agrismart.platform.system.vo;

import java.util.List;

/**
 * 操作日志分页响应。
 *
 * <p>对应接口设计报告 5.15。</p>
 */
public record LogListVO(long total, int page, int size, List<Item> records) {

  /**
   * 操作日志记录。
   *
   * @param id       日志 id
   * @param operator 操作人
   * @param ip       客户端 IP
   * @param module   操作模块
   * @param content  操作内容
   * @param duration 耗时（毫秒）
   * @param time     操作时间
   * @param status   执行结果 success/fail
   */
  public record Item(
      long id,
      String operator,
      String ip,
      String module,
      String content,
      int duration,
      String time,
      String status
  ) {
  }
}
