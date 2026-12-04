package com.agrismart.platform.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.agrismart.platform.auth.dto.LoginRequest;
import com.agrismart.platform.auth.dto.LoginResponse;
import com.agrismart.platform.auth.mapper.UserAuthRow;
import com.agrismart.platform.auth.mapper.UserRepository;
import com.agrismart.platform.auth.security.JwtTokenProvider;
import com.agrismart.platform.auth.service.AuthService;
import com.agrismart.platform.auth.service.LoginAttemptService;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 登录业务单元测试。
 *
 * <p>覆盖正常登录、账号不存在、密码错误、账号锁定、账号禁用等核心分支；
 * 密码校验使用真实 BCrypt 编码器，仓储与锁定服务使用 Mock。</p>
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  private static final String JWT_SECRET = "agrismart-test-secret-key-for-jwt-2026";

  @Mock
  private UserRepository userRepository;

  @Mock
  private LoginAttemptService loginAttemptService;

  private PasswordEncoder passwordEncoder;
  private JwtTokenProvider jwtTokenProvider;
  private AuthService authService;

  @BeforeEach
  void setUp() {
    // 测试环境降低 BCrypt 成本以缩短执行时间，生产使用 10 轮
    passwordEncoder = new BCryptPasswordEncoder(4);
    jwtTokenProvider = new JwtTokenProvider(JWT_SECRET, 120);
    authService = new AuthService(userRepository, passwordEncoder, jwtTokenProvider,
        loginAttemptService);
  }

  @Test
  @DisplayName("正常登录：返回 JWT 与用户信息，并清除失败计数")
  void loginSuccess() {
    UserAuthRow user = new UserAuthRow(1L, "admin", passwordEncoder.encode("admin123"),
        "超级管理员·陈总", null, true, "super_admin");
    when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));

    LoginResponse response = authService.login(new LoginRequest("admin", "admin123"));

    assertThat(response.tokenType()).isEqualTo("Bearer");
    assertThat(response.expiresIn()).isEqualTo(7200);
    assertThat(response.token().split("\\.")).hasSize(3);
    assertThat(response.user().id()).isEqualTo(1L);
    assertThat(response.user().username()).isEqualTo("admin");
    assertThat(response.user().nickname()).isEqualTo("超级管理员·陈总");
    assertThat(response.user().avatar()).isEmpty();
    assertThat(response.user().role()).isEqualTo("super_admin");
    assertThat(response.user().parks()).isNull();
    assertThat(response.user().plots()).isNull();

    Claims claims = Jwts.parserBuilder()
        .setSigningKey(JWT_SECRET.getBytes(StandardCharsets.UTF_8))
        .build()
        .parseClaimsJws(response.token())
        .getBody();
    assertThat(claims.getSubject()).isEqualTo("admin");
    assertThat(((Number) claims.get("uid")).longValue()).isEqualTo(1L);
    assertThat(claims.get("role")).isEqualTo("super_admin");

    verify(loginAttemptService).onSuccess("admin");
  }

  @Test
  @DisplayName("账号不存在：返回 40101，且不记录失败次数")
  void loginUserNotFound() {
    when(userRepository.findByUsername("nobody")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> authService.login(new LoginRequest("nobody", "whatever123")))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.LOGIN_FAILED);
          assertThat(exception.getMessage()).isEqualTo("用户名或密码错误");
        });

    verify(loginAttemptService).isLocked("nobody");
    verify(loginAttemptService, never()).onFailure(anyString());
  }

  @Test
  @DisplayName("密码错误：返回 40101 并记录一次失败")
  void loginWrongPassword() {
    UserAuthRow user = new UserAuthRow(2L, "zy", passwordEncoder.encode("manager123"),
        "园区主管·王管理", "", true, "park_manager");
    when(userRepository.findByUsername("zy")).thenReturn(Optional.of(user));

    assertThatThrownBy(() -> authService.login(new LoginRequest("zy", "wrong123")))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.LOGIN_FAILED);
          assertThat(exception.getMessage()).isEqualTo("用户名或密码错误");
        });

    verify(loginAttemptService).onFailure("zy");
  }

  @Test
  @DisplayName("账号锁定：返回 42301，不再查询用户")
  void loginLockedAccount() {
    when(loginAttemptService.isLocked("admin")).thenReturn(true);

    assertThatThrownBy(() -> authService.login(new LoginRequest("admin", "admin123")))
        .isInstanceOfSatisfying(BusinessException.class, exception ->
            assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_LOCKED));

    verifyNoInteractions(userRepository);
  }

  @Test
  @DisplayName("账号禁用：返回 40300 并提示联系管理员")
  void loginDisabledAccount() {
    UserAuthRow user = new UserAuthRow(3L, "zhangsan", passwordEncoder.encode("farmer123"),
        "农户·张大山", "", false, "farmer");
    when(userRepository.findByUsername("zhangsan")).thenReturn(Optional.of(user));

    assertThatThrownBy(() -> authService.login(new LoginRequest("zhangsan", "farmer123")))
        .isInstanceOfSatisfying(BusinessException.class, exception -> {
          assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
          assertThat(exception.getMessage()).isEqualTo("账号已被禁用，请联系管理员");
        });
  }
}
