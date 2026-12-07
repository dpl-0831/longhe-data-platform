package com.agrismart.platform.common.exception;

import com.agrismart.platform.common.api.ApiResponse;
import jakarta.validation.ConstraintViolationException;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/**
 * 全局异常处理器。
 *
 * <p>将参数校验失败、请求体解析失败与业务异常统一转换为
 * code/message/data 结构，并返回真实的 HTTP 状态码。</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  /**
   * 业务异常：按错误码返回对应的 HTTP 状态码与业务码。
   */
  @ExceptionHandler(BusinessException.class)
  public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException exception) {
    ErrorCode errorCode = exception.getErrorCode();
    log.warn("业务异常 code={} message={}", errorCode.getCode(), exception.getMessage());
    return build(errorCode, exception.getMessage());
  }

  /**
   * 请求体参数校验失败（@Valid）：返回 42200，提示首个校验错误。
   */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiResponse<Void>> handleValidationException(
      MethodArgumentNotValidException exception) {
    String message = exception.getBindingResult().getFieldErrors().stream()
        .findFirst()
        .map(FieldError::getDefaultMessage)
        .orElse(ErrorCode.VALIDATION_FAILED.getMessage());
    log.warn("参数校验失败 message={}", message);
    return build(ErrorCode.VALIDATION_FAILED, message);
  }

  /**
   * 查询参数类型不匹配（如日期格式错误、parkId 非数字）：返回 42200。
   */
  @ExceptionHandler({MethodArgumentTypeMismatchException.class,
      MissingServletRequestParameterException.class})
  public ResponseEntity<ApiResponse<Void>> handleParameterTypeMismatch(Exception exception) {
    log.warn("请求参数格式错误 message={}", exception.getMessage());
    return build(ErrorCode.VALIDATION_FAILED, "请求参数格式不正确");
  }

  /**
   * 查询参数约束校验失败（@Min/@Max 等）：返回 42200。
   */
  @ExceptionHandler(HandlerMethodValidationException.class)
  public ResponseEntity<ApiResponse<Void>> handleMethodValidation(
      HandlerMethodValidationException exception) {
    String message = exception.getAllValidationResults().stream()
        .flatMap(result -> result.getResolvableErrors().stream())
        .map(MessageSourceResolvable::getDefaultMessage)
        .filter(Objects::nonNull)
        .findFirst()
        .orElse(ErrorCode.VALIDATION_FAILED.getMessage());
    log.warn("请求参数校验失败 message={}", message);
    return build(ErrorCode.VALIDATION_FAILED, message);
  }

  /**
   * 方法级参数校验失败（@Validated 场景）：返回 42200。
   */
  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(
      ConstraintViolationException exception) {
    String message = exception.getConstraintViolations().stream()
        .findFirst()
        .map(violation -> violation.getMessage())
        .orElse(ErrorCode.VALIDATION_FAILED.getMessage());
    log.warn("请求参数校验失败 message={}", message);
    return build(ErrorCode.VALIDATION_FAILED, message);
  }

  /**
   * 请求体缺失或 JSON 解析失败：返回 40000。
   */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ApiResponse<Void>> handleUnreadableBody(
      HttpMessageNotReadableException exception) {
    log.warn("请求体解析失败 message={}", exception.getMessage());
    return build(ErrorCode.BAD_REQUEST, ErrorCode.BAD_REQUEST.getMessage());
  }

  /**
   * Content-Type 不受支持：按请求格式错误处理，返回 40000。
   */
  @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
  public ResponseEntity<ApiResponse<Void>> handleMediaTypeNotSupported(
      HttpMediaTypeNotSupportedException exception) {
    log.warn("请求 Content-Type 不受支持 message={}", exception.getMessage());
    return build(ErrorCode.BAD_REQUEST, ErrorCode.BAD_REQUEST.getMessage());
  }

  /**
   * 上传文件超过大小限制：返回 42200。
   */
  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ResponseEntity<ApiResponse<Void>> handleMaxUploadSize(
      MaxUploadSizeExceededException exception) {
    log.warn("上传文件超过大小限制 message={}", exception.getMessage());
    return build(ErrorCode.VALIDATION_FAILED, "上传文件大小不能超过10MB");
  }

  /**
   * 缺少上传文件参数：返回 42200。
   */
  @ExceptionHandler(MissingServletRequestPartException.class)
  public ResponseEntity<ApiResponse<Void>> handleMissingPart(
      MissingServletRequestPartException exception) {
    log.warn("缺少上传文件参数 message={}", exception.getMessage());
    return build(ErrorCode.VALIDATION_FAILED, "缺少上传文件参数 file");
  }

  /**
   * 兜底异常：记录完整堆栈，对外仅返回 50000，避免泄露内部实现细节。
   */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiResponse<Void>> handleUnexpectedException(Exception exception) {
    log.error("未处理异常", exception);
    return build(ErrorCode.INTERNAL_ERROR, ErrorCode.INTERNAL_ERROR.getMessage());
  }

  private ResponseEntity<ApiResponse<Void>> build(ErrorCode errorCode, String message) {
    return ResponseEntity.status(errorCode.getHttpStatus())
        .body(ApiResponse.failure(errorCode.getCode(), message));
  }
}
