package com.agrismart.platform.common.exception;

/**
 * 业务异常。
 *
 * <p>由全局异常处理器转换为统一的错误响应，携带错误码与 HTTP 状态码。</p>
 */
public class BusinessException extends RuntimeException {

  private final ErrorCode errorCode;

  public BusinessException(ErrorCode errorCode) {
    super(errorCode.getMessage());
    this.errorCode = errorCode;
  }

  /**
   * 使用错误码但自定义提示信息（如账号被禁用、未分配角色等细分场景）。
   *
   * @param errorCode 错误码
   * @param message   自定义提示信息
   */
  public BusinessException(ErrorCode errorCode, String message) {
    super(message);
    this.errorCode = errorCode;
  }

  public ErrorCode getErrorCode() {
    return errorCode;
  }
}
