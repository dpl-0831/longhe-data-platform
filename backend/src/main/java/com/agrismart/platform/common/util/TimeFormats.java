package com.agrismart.platform.common.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 接口时间格式化工具。
 *
 * <p>接口设计报告约定响应时间为 "yyyy-MM-dd HH:mm:ss"，维修工单列表使用
 * "yyyy-MM-dd HH:mm"，遥测曲线使用 "HH:mm"。统一在此定义，避免各服务
 * 出现不一致的格式。</p>
 */
public final class TimeFormats {

  /** 完整时间：yyyy-MM-dd HH:mm:ss */
  public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  /** 分钟级时间：yyyy-MM-dd HH:mm */
  public static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

  /** 时刻：HH:mm */
  public static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

  /** 精确时刻：HH:mm:ss */
  public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

  private TimeFormats() {
  }

  /**
   * 格式化为完整时间。
   *
   * @param value 时间，可为空
   * @return 格式化结果，空值返回 null
   */
  public static String dateTime(LocalDateTime value) {
    return value == null ? null : value.format(DATE_TIME);
  }

  /**
   * 格式化为分钟级时间。
   *
   * @param value 时间，可为空
   * @return 格式化结果，空值返回 null
   */
  public static String minute(LocalDateTime value) {
    return value == null ? null : value.format(MINUTE);
  }

  /**
   * 格式化为时刻。
   *
   * @param value 时间，可为空
   * @return 格式化结果，空值返回 null
   */
  public static String clock(LocalDateTime value) {
    return value == null ? null : value.format(CLOCK);
  }

  /**
   * 格式化为精确时刻。
   *
   * @param value 时间，可为空
   * @return 格式化结果，空值返回 null
   */
  public static String time(LocalDateTime value) {
    return value == null ? null : value.format(TIME);
  }
}
