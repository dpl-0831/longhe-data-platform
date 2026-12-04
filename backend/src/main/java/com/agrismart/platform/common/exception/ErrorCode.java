package com.agrismart.platform.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 业务错误码。
 *
 * <p>取值与接口设计报告“错误响应”表逐条对应，HTTP 状态码与业务码同时返回，
 * 便于前端 request.js 按 HTTP 状态码处理登录态、按业务码定位具体原因。</p>
 */
public enum ErrorCode {

  /** 请求格式错误：JSON 解析失败、缺少请求体 */
  BAD_REQUEST(HttpStatus.BAD_REQUEST, 40000, "请求格式错误"),

  /** 未认证或令牌过期 */
  UNAUTHORIZED(HttpStatus.UNAUTHORIZED, 40100, "未认证或令牌过期"),

  /** 用户名或密码错误（账号不存在与密码错误合并，避免账号枚举） */
  LOGIN_FAILED(HttpStatus.UNAUTHORIZED, 40101, "用户名或密码错误"),

  /** 令牌已过期 */
  TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, 40102, "令牌已过期"),

  /** 令牌无效 */
  TOKEN_INVALID(HttpStatus.UNAUTHORIZED, 40103, "令牌无效"),

  /** 无权限访问 */
  FORBIDDEN(HttpStatus.FORBIDDEN, 40300, "无权限访问"),

  /** 资源不存在 */
  RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, 40401, "资源不存在"),

  /** 溯源码无效 */
  TRACE_CODE_INVALID(HttpStatus.NOT_FOUND, 40402, "溯源码无效"),

  /** 库存不足 */
  STOCK_INSUFFICIENT(HttpStatus.CONFLICT, 40901, "库存不足"),

  /** 批次号或溯源码重复 */
  TRACE_CODE_DUPLICATED(HttpStatus.CONFLICT, 40902, "批次号或溯源码重复"),

  /** 设备 MAC 已存在 */
  DEVICE_MAC_EXISTS(HttpStatus.CONFLICT, 40903, "设备 MAC 已存在"),

  /** 摄像头已离线 */
  CAMERA_OFFLINE(HttpStatus.CONFLICT, 40904, "摄像头已离线"),

  /** 用户名已存在 */
  USERNAME_EXISTS(HttpStatus.CONFLICT, 40905, "用户名已存在"),

  /** 角色被占用 */
  ROLE_IN_USE(HttpStatus.CONFLICT, 40906, "角色被占用"),

  /** 任务状态不允许 */
  TASK_STATUS_INVALID(HttpStatus.CONFLICT, 40907, "任务状态不允许"),

  /** 数据重复 */
  DATA_DUPLICATED(HttpStatus.CONFLICT, 40908, "数据重复"),

  /** 参数校验失败 */
  VALIDATION_FAILED(HttpStatus.UNPROCESSABLE_ENTITY, 42200, "参数校验失败"),

  /** 导出或日期参数校验失败 */
  EXPORT_PARAM_INVALID(HttpStatus.UNPROCESSABLE_ENTITY, 42201, "导出或日期参数校验失败"),

  /** 账号已锁定 */
  ACCOUNT_LOCKED(HttpStatus.LOCKED, 42301, "账号已锁定，请 15 分钟后重试"),

  /** 请求过于频繁 */
  TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, 42900, "请求过于频繁"),

  /** 服务器内部错误 */
  INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, 50000, "服务器内部错误");

  private final HttpStatus httpStatus;
  private final int code;
  private final String message;

  ErrorCode(HttpStatus httpStatus, int code, String message) {
    this.httpStatus = httpStatus;
    this.code = code;
    this.message = message;
  }

  public HttpStatus getHttpStatus() {
    return httpStatus;
  }

  public int getCode() {
    return code;
  }

  public String getMessage() {
    return message;
  }
}
