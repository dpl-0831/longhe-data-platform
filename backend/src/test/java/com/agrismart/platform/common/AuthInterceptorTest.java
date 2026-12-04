package com.agrismart.platform.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.agrismart.platform.auth.security.JwtTokenProvider;
import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.common.auth.TokenBlacklistService;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 鉴权拦截器单元测试。
 *
 * <p>覆盖缺失令牌、非 Bearer 格式、非法令牌、过期令牌、撤销令牌、
 * 越权访问、预检放行与正常令牌等场景。</p>
 */
class AuthInterceptorTest {

  private static final String SECRET = "agrismart-platform-jwt-secret-key-2026-please-change";

  private final JwtTokenProvider jwtTokenProvider = new JwtTokenProvider(SECRET, 120);
  private final TokenBlacklistService tokenBlacklistService = new TokenBlacklistService();
  private final AuthInterceptor authInterceptor =
      new AuthInterceptor(jwtTokenProvider, tokenBlacklistService);

  @Test
  @DisplayName("缺失 Authorization 头：返回 40100")
  void missingHeader() {
    assertErrorCode(ErrorCode.UNAUTHORIZED, request(null));
  }

  @Test
  @DisplayName("非 Bearer 令牌：返回 40100")
  void notBearerHeader() {
    assertErrorCode(ErrorCode.UNAUTHORIZED, request("Basic abc"));
  }

  @Test
  @DisplayName("令牌格式非法：返回 40103")
  void invalidToken() {
    assertErrorCode(ErrorCode.TOKEN_INVALID, request("Bearer not-a-jwt"));
  }

  @Test
  @DisplayName("令牌已过期：返回 40102")
  void expiredToken() {
    String expiredToken = Jwts.builder()
        .setSubject("admin")
        .claim("uid", 1L)
        .claim("role", "super_admin")
        .setIssuedAt(Date.from(Instant.now().minusSeconds(7200)))
        .setExpiration(Date.from(Instant.now().minusSeconds(3600)))
        .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)),
            SignatureAlgorithm.HS256)
        .compact();

    assertErrorCode(ErrorCode.TOKEN_EXPIRED, request("Bearer " + expiredToken));
  }

  @Test
  @DisplayName("有效令牌：写入用户 id、用户名与角色")
  void validToken() {
    String token = jwtTokenProvider.createToken(3L, "zhangsan", "farmer");
    MockHttpServletRequest request = request("Bearer " + token);

    assertTrue(authInterceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
    assertEquals(3L, request.getAttribute(AuthInterceptor.ATTR_USER_ID));
    assertEquals("zhangsan", request.getAttribute(AuthInterceptor.ATTR_USERNAME));
    assertEquals("farmer", request.getAttribute(AuthInterceptor.ATTR_ROLE));
  }

  @Test
  @DisplayName("令牌已撤销：返回 40100")
  void revokedToken() {
    String token = jwtTokenProvider.createToken(1L, "admin", "super_admin");
    tokenBlacklistService.revoke(token, jwtTokenProvider.expirationOf(token));

    assertErrorCode(ErrorCode.UNAUTHORIZED, request("Bearer " + token));
  }

  @Test
  @DisplayName("农户访问系统管理接口：返回 40300")
  void farmerForbiddenSystem() {
    String token = jwtTokenProvider.createToken(3L, "zhangsan", "farmer");
    MockHttpServletRequest request =
        new MockHttpServletRequest("GET", "/api/v1/system/users");
    request.addHeader("Authorization", "Bearer " + token);

    assertErrorCode(ErrorCode.FORBIDDEN, request);
  }

  @Test
  @DisplayName("OPTIONS 预检请求：直接放行")
  void optionsPreflight() {
    MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/v1/system/users");

    assertTrue(authInterceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
  }

  private void assertErrorCode(ErrorCode expected, MockHttpServletRequest request) {
    BusinessException exception = assertThrows(BusinessException.class,
        () -> authInterceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
    assertEquals(expected, exception.getErrorCode());
  }

  private MockHttpServletRequest request(String authorization) {
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/v1/dashboard/farmer");
    if (authorization != null) {
      request.addHeader("Authorization", authorization);
    }
    return request;
  }
}
