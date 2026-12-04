package com.agrismart.platform.auth.service;

import com.agrismart.platform.auth.dto.LoginRequest;
import com.agrismart.platform.auth.dto.LoginResponse;
import com.agrismart.platform.auth.dto.LoginUserVO;
import com.agrismart.platform.auth.mapper.UserAuthRow;
import com.agrismart.platform.auth.mapper.UserRepository;
import com.agrismart.platform.auth.security.JwtTokenProvider;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 登录业务服务。
 *
 * <p>处理流程：账号锁定校验 → 用户查询 → BCrypt 密码比对 → 账号状态与角色校验
 * → 签发 JWT。用户不存在与密码错误统一返回 40101，避免账号枚举；
 * 用户不存在时仍执行一次 BCrypt 比对，抹平响应时间差异。</p>
 */
@Service
public class AuthService {

  private static final Logger log = LoggerFactory.getLogger(AuthService.class);

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtTokenProvider jwtTokenProvider;
  private final LoginAttemptService loginAttemptService;

  /** 用户不存在时用于比对的占位哈希，避免通过响应时间探测账号是否存在 */
  private final String dummyPasswordHash;

  public AuthService(UserRepository userRepository,
      PasswordEncoder passwordEncoder,
      JwtTokenProvider jwtTokenProvider,
      LoginAttemptService loginAttemptService) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtTokenProvider = jwtTokenProvider;
    this.loginAttemptService = loginAttemptService;
    this.dummyPasswordHash = passwordEncoder.encode("dummy-password-for-timing");
  }

  /**
   * 用户登录。
   *
   * @param request 登录请求（已完成参数格式校验）
   * @return 令牌与用户信息
   * @throws BusinessException 账号锁定、用户名或密码错误、账号禁用等业务异常
   */
  public LoginResponse login(LoginRequest request) {
    String username = request.username();
    log.info("登录校验开始 username={}", username);

    if (loginAttemptService.isLocked(username)) {
      log.warn("登录失败：账号处于锁定期 username={}", username);
      throw new BusinessException(ErrorCode.ACCOUNT_LOCKED);
    }

    Optional<UserAuthRow> userOptional = userRepository.findByUsername(username);
    if (userOptional.isEmpty()) {
      // 与真实密码校验保持同等耗时，防止通过响应时间枚举账号
      passwordEncoder.matches(request.password(), dummyPasswordHash);
      log.warn("登录失败：账号不存在 username={}", username);
      throw new BusinessException(ErrorCode.LOGIN_FAILED);
    }

    UserAuthRow user = userOptional.get();
    if (!passwordEncoder.matches(request.password(), user.passwordHash())) {
      loginAttemptService.onFailure(username);
      log.warn("登录失败：密码错误 userId={} username={}", user.id(), username);
      throw new BusinessException(ErrorCode.LOGIN_FAILED);
    }

    if (!user.enabled()) {
      log.warn("登录失败：账号已禁用 userId={} username={}", user.id(), username);
      throw new BusinessException(ErrorCode.FORBIDDEN, "账号已被禁用，请联系管理员");
    }

    if (user.roleCode() == null || user.roleCode().isBlank()) {
      log.warn("登录失败：账号未分配角色 userId={} username={}", user.id(), username);
      throw new BusinessException(ErrorCode.FORBIDDEN, "账号未分配角色，请联系管理员");
    }

    loginAttemptService.onSuccess(username);
    String token = jwtTokenProvider.createToken(user.id(), user.username(), user.roleCode());

    LoginUserVO userVO = new LoginUserVO(
        user.id(),
        user.username(),
        user.name(),
        user.avatar() == null ? "" : user.avatar(),
        user.roleCode(),
        null,
        null
    );
    LoginResponse response = new LoginResponse(
        token, "Bearer", jwtTokenProvider.getExpireSeconds(), userVO);

    log.info("登录成功 userId={} username={} role={} expiresIn={}",
        user.id(), user.username(), user.roleCode(), response.expiresIn());
    return response;
  }
}
