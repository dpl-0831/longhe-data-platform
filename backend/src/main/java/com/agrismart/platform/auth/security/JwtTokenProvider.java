package com.agrismart.platform.auth.security;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * JWT 令牌签发组件。
 *
 * <p>使用 HS256 对称签名，载荷包含用户 id、用户名与角色编码；
 * 有效期默认 120 分钟，与接口设计报告约定的 expiresIn=7200 秒一致。</p>
 */
@Component
public class JwtTokenProvider {

  private final Key signingKey;
  private final long expireSeconds;

  public JwtTokenProvider(
      @Value("${agrismart.jwt.secret}") String secret,
      @Value("${agrismart.jwt.expire-minutes:120}") long expireMinutes) {
    this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    this.expireSeconds = expireMinutes * 60;
  }

  /**
   * 签发访问令牌。
   *
   * @param userId   用户 id
   * @param username 登录账号（写入 sub）
   * @param roleCode 角色编码
   * @return 签名后的 JWT 字符串
   */
  public String createToken(long userId, String username, String roleCode) {
    Instant now = Instant.now();
    return Jwts.builder()
        .setId(UUID.randomUUID().toString())
        .setSubject(username)
        .claim("uid", userId)
        .claim("role", roleCode)
        .setIssuedAt(Date.from(now))
        .setExpiration(Date.from(now.plusSeconds(expireSeconds)))
        .signWith(signingKey, SignatureAlgorithm.HS256)
        .compact();
  }

  /**
   * 校验并解析访问令牌。
   *
   * <p>签名错误、格式非法或载荷缺失统一返回 40103；令牌过期返回 40102，
   * 由全局异常处理器转换为统一错误响应。</p>
   *
   * @param token 访问令牌（不含 Bearer 前缀）
   * @return 令牌载荷
   * @throws BusinessException 令牌过期或无效
   */
  public TokenPayload parseToken(String token) {
    try {
      Claims claims = Jwts.parserBuilder()
          .setSigningKey(signingKey)
          .build()
          .parseClaimsJws(token)
          .getBody();
      Number userId = claims.get("uid", Number.class);
      String username = claims.getSubject();
      if (userId == null || username == null || username.isBlank()) {
        throw new BusinessException(ErrorCode.TOKEN_INVALID);
      }
      String role = claims.get("role", String.class);
      return new TokenPayload(userId.longValue(), username, role == null ? "" : role);
    } catch (ExpiredJwtException exception) {
      throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
    } catch (JwtException | IllegalArgumentException exception) {
      throw new BusinessException(ErrorCode.TOKEN_INVALID);
    }
  }

  /**
   * 获取令牌过期时间，用于退出登录或改密后加入黑名单。
   *
   * <p>令牌非法或解析失败时返回当前时间，使黑名单条目立即过期。</p>
   *
   * @param token 访问令牌（不含 Bearer 前缀）
   * @return 过期时间
   */
  public Instant expirationOf(String token) {
    try {
      Claims claims = Jwts.parserBuilder()
          .setSigningKey(signingKey)
          .build()
          .parseClaimsJws(token)
          .getBody();
      Date expiration = claims.getExpiration();
      return expiration == null ? Instant.now() : expiration.toInstant();
    } catch (JwtException | IllegalArgumentException exception) {
      return Instant.now();
    }
  }

  /**
   * 令牌载荷。
   *
   * @param userId   用户 id
   * @param username 登录账号
   * @param role     角色编码
   */
  public record TokenPayload(long userId, String username, String role) {
  }

  /**
   * 令牌有效期（秒）。
   *
   * @return 有效期秒数，如 7200
   */
  public int getExpireSeconds() {
    return Math.toIntExact(expireSeconds);
  }
}
