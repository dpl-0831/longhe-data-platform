package com.agrismart.platform.auth.controller;

import com.agrismart.platform.auth.dto.ChangePasswordRequest;
import com.agrismart.platform.auth.dto.LoginRequest;
import com.agrismart.platform.auth.dto.LoginResponse;
import com.agrismart.platform.auth.dto.UpdateProfileRequest;
import com.agrismart.platform.auth.service.AuthProfileService;
import com.agrismart.platform.auth.service.AuthService;
import com.agrismart.platform.auth.vo.AvatarVO;
import com.agrismart.platform.auth.vo.PasswordChangeVO;
import com.agrismart.platform.auth.vo.ProfileUpdateVO;
import com.agrismart.platform.auth.vo.ProfileVO;
import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.common.auth.AuthInterceptor;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 认证与权限接口。
 *
 * <p>应用上下文路径为 /api，本控制器路径为 /v1/auth，
 * 登录接口最终路径：POST /api/v1/auth/login（与接口设计报告一致）。</p>
 */
@RestController
@RequestMapping("/v1/auth")
public class AuthController {

  private static final String BEARER_PREFIX = "Bearer ";

  private final AuthService authService;
  private final AuthProfileService authProfileService;

  public AuthController(AuthService authService, AuthProfileService authProfileService) {
    this.authService = authService;
    this.authProfileService = authProfileService;
  }

  /**
   * 用户登录。
   *
   * @param request 登录请求体，字段校验失败返回 42200
   * @return 统一响应结构，data 中包含 token、tokenType、expiresIn、user
   */
  @PostMapping("/login")
  public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
    return ApiResponse.success(authService.login(request));
  }

  /**
   * 退出登录：当前令牌立即失效。
   *
   * @param authorization 请求头 Authorization，形如 Bearer {token}
   * @return data 为 null
   */
  @PostMapping("/logout")
  public ApiResponse<Void> logout(
      @RequestHeader(value = "Authorization", required = false) String authorization) {
    authProfileService.logout(resolveToken(authorization));
    return ApiResponse.success(null);
  }

  /**
   * 查看当前登录用户个人资料。
   *
   * @param userId 当前登录用户 id
   * @return 个人资料
   */
  @GetMapping("/profile")
  public ApiResponse<ProfileVO> profile(
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long userId) {
    return ApiResponse.success(authProfileService.profile(userId));
  }

  /**
   * 更新当前登录用户个人资料。
   *
   * @param userId  当前登录用户 id
   * @param request 更新请求
   * @return 更新结果
   */
  @PutMapping("/profile")
  public ApiResponse<ProfileUpdateVO> updateProfile(
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long userId,
      @Valid @RequestBody UpdateProfileRequest request) {
    return ApiResponse.success(authProfileService.updateProfile(userId, request));
  }

  /**
   * 修改密码，成功后当前令牌立即失效。
   *
   * @param userId        当前登录用户 id
   * @param authorization 请求头 Authorization
   * @param request       修改密码请求
   * @return forceReLogin=true 与修改时间
   */
  @PutMapping("/password")
  public ApiResponse<PasswordChangeVO> changePassword(
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long userId,
      @RequestHeader(value = "Authorization", required = false) String authorization,
      @Valid @RequestBody ChangePasswordRequest request) {
    return ApiResponse.success(
        authProfileService.changePassword(userId, request, resolveToken(authorization)));
  }

  /**
   * 上传头像。
   *
   * @param userId 当前登录用户 id
   * @param file   头像文件（字段名 file）
   * @return 头像访问地址
   */
  @PostMapping("/avatar")
  public ApiResponse<AvatarVO> uploadAvatar(
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long userId,
      @RequestPart("file") MultipartFile file) {
    return ApiResponse.success(authProfileService.uploadAvatar(userId, file));
  }

  private String resolveToken(String authorization) {
    if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
      return null;
    }
    return authorization.substring(BEARER_PREFIX.length()).trim();
  }
}
