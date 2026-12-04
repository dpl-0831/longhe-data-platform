package com.agrismart.platform.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 密码加密配置。
 *
 * <p>数据库 sys_user.password 存储 BCrypt 慢哈希（自动内置随机盐，60 字符），
 * 登录校验与修改密码均通过 BCrypt 比对，任何位置不出现明文密码。</p>
 */
@Configuration
public class PasswordConfig {

  /** BCrypt 计算成本：10 轮，兼顾安全性与登录响应时间 */
  private static final int BCRYPT_STRENGTH = 10;

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(BCRYPT_STRENGTH);
  }
}
