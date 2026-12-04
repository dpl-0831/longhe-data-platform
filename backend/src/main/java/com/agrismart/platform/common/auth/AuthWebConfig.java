package com.agrismart.platform.common.auth;

import com.agrismart.platform.auth.security.JwtTokenProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 接口鉴权配置。
 *
 * <p>默认对 /v1/** 全量启用令牌校验，登录接口放行；单元测试可通过
 * agrismart.auth.enabled=false 关闭拦截器，专注于控制器行为验证。</p>
 */
@Configuration
@ConditionalOnProperty(name = "agrismart.auth.enabled", havingValue = "true",
    matchIfMissing = true)
public class AuthWebConfig implements WebMvcConfigurer {

  private final JwtTokenProvider jwtTokenProvider;
  private final TokenBlacklistService tokenBlacklistService;

  public AuthWebConfig(JwtTokenProvider jwtTokenProvider,
      TokenBlacklistService tokenBlacklistService) {
    this.jwtTokenProvider = jwtTokenProvider;
    this.tokenBlacklistService = tokenBlacklistService;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(new AuthInterceptor(jwtTokenProvider, tokenBlacklistService))
        .addPathPatterns("/v1/**")
        .excludePathPatterns("/v1/auth/login");
  }
}
