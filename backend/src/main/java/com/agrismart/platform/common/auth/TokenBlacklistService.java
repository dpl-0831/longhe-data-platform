package com.agrismart.platform.common.auth;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 令牌黑名单。
 *
 * <p>用于退出登录与修改密码后立即失效当前令牌。JWT 本身无状态，
 * 这里以令牌原文为键记录其过期时间，请求命中黑名单时返回 40100；
 * 访问时顺带清理已过期条目，避免内存无限增长（当前为单实例内存实现）。</p>
 */
@Component
public class TokenBlacklistService {

  private static final Logger log = LoggerFactory.getLogger(TokenBlacklistService.class);

  private final Map<String, Instant> revokedTokens = new ConcurrentHashMap<>();

  /**
   * 将令牌加入黑名单。
   *
   * @param token     令牌原文
   * @param expiresAt 令牌过期时间
   */
  public void revoke(String token, Instant expiresAt) {
    if (token == null || token.isBlank()) {
      return;
    }
    Instant expiration = expiresAt == null ? Instant.now() : expiresAt;
    revokedTokens.put(token, expiration);
    log.info("令牌已加入黑名单 expiresAt={}", expiration);
  }

  /**
   * 判断令牌是否已被撤销。
   *
   * @param token 令牌原文
   * @return true 表示已失效
   */
  public boolean isRevoked(String token) {
    if (token == null || token.isBlank()) {
      return false;
    }
    purgeExpired();
    Instant expiration = revokedTokens.get(token);
    return expiration != null && expiration.isAfter(Instant.now());
  }

  private void purgeExpired() {
    Instant now = Instant.now();
    revokedTokens.entrySet().removeIf(entry -> entry.getValue().isBefore(now));
  }
}
