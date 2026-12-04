package com.agrismart.platform.auth.service;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 登录失败计数与账号锁定服务。
 *
 * <p>连续失败达到阈值后锁定账号一段时间，对应错误码 42301；
 * 登录成功后清零计数。当前为单实例内存实现，后续可替换为 Redis 以支持集群部署。</p>
 */
@Service
public class LoginAttemptService {

  private final int maxFailures;
  private final long lockMillis;

  /** 用户名（小写）→ 失败次数与锁定截止时间 */
  private final Map<String, AttemptState> attemptStates = new ConcurrentHashMap<>();

  public LoginAttemptService(
      @Value("${agrismart.login.max-failures:5}") int maxFailures,
      @Value("${agrismart.login.lock-minutes:15}") long lockMinutes) {
    this.maxFailures = maxFailures;
    this.lockMillis = lockMinutes * 60 * 1000;
  }

  /**
   * 判断账号当前是否处于锁定状态；锁定已过期时自动清除计数。
   *
   * @param username 登录用户名
   * @return true 表示仍在锁定期内
   */
  public boolean isLocked(String username) {
    String key = normalize(username);
    AttemptState state = attemptStates.get(key);
    if (state == null || state.lockedUntil() == null) {
      return false;
    }
    if (Instant.now().isBefore(state.lockedUntil())) {
      return true;
    }
    attemptStates.remove(key);
    return false;
  }

  /**
   * 记录一次登录失败，达到阈值时写入锁定截止时间。
   *
   * @param username 登录用户名
   */
  public void onFailure(String username) {
    String key = normalize(username);
    attemptStates.compute(key, (ignored, state) -> {
      int failures = (state == null ? 0 : state.failures()) + 1;
      Instant lockedUntil = failures >= maxFailures
          ? Instant.now().plusMillis(lockMillis)
          : null;
      return new AttemptState(failures, lockedUntil);
    });
  }

  /**
   * 登录成功后清除失败计数。
   *
   * @param username 登录用户名
   */
  public void onSuccess(String username) {
    attemptStates.remove(normalize(username));
  }

  private String normalize(String username) {
    return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
  }

  /**
   * 单用户的失败计数状态。
   *
   * @param failures    连续失败次数
   * @param lockedUntil 锁定截止时间，未锁定为 null
   */
  private record AttemptState(int failures, Instant lockedUntil) {
  }
}
