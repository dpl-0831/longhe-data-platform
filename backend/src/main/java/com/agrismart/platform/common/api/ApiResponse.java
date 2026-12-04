package com.agrismart.platform.common.api;

/**
 * 统一响应结构。
 *
 * <p>对应接口设计报告第 4 章：code 为 0 表示成功，非 0 表示业务错误；
 * message 为提示信息；data 为业务数据，失败时为 null；
 * timestamp 为服务端响应时间（毫秒时间戳，报告中的可选字段）。</p>
 *
 * @param <T> 业务数据类型
 */
public class ApiResponse<T> {

  /** 业务码：0 成功，非 0 失败 */
  private final int code;

  /** 提示信息 */
  private final String message;

  /** 业务数据 */
  private final T data;

  /** 服务端响应时间（毫秒时间戳） */
  private final long timestamp;

  private ApiResponse(int code, String message, T data) {
    this.code = code;
    this.message = message;
    this.data = data;
    this.timestamp = System.currentTimeMillis();
  }

  /**
   * 构造成功响应。
   *
   * @param data 业务数据
   * @param <T>  业务数据类型
   * @return code=0、message=success 的响应
   */
  public static <T> ApiResponse<T> success(T data) {
    return new ApiResponse<>(0, "success", data);
  }

  /**
   * 构造失败响应。
   *
   * @param code    业务码
   * @param message 提示信息
   * @param <T>     业务数据类型
   * @return data 为 null 的失败响应
   */
  public static <T> ApiResponse<T> failure(int code, String message) {
    return new ApiResponse<>(code, message, null);
  }

  public int getCode() {
    return code;
  }

  public String getMessage() {
    return message;
  }

  public T getData() {
    return data;
  }

  public long getTimestamp() {
    return timestamp;
  }
}
