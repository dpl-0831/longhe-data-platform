package com.agrismart.platform.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 跨域访问配置。
 *
 * <p>前后端分离部署时前端运行在 5173/5174 等端口，需由后端显式放行。
 * 允许来源通过 agrismart.cors.allowed-origins 配置，默认覆盖 Vite 开发端口
 * 与 8080 本机调试端口；OPTIONS 预检请求不携带令牌，由鉴权拦截器直接放行。</p>
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

  private final String[] allowedOrigins;

  public CorsConfig(
      @Value("${agrismart.cors.allowed-origins:http://localhost:5173,http://localhost:5174,http://localhost:4173,http://localhost:8080}")
      String[] allowedOrigins) {
    this.allowedOrigins = allowedOrigins;
  }

  @Override
  public void addCorsMappings(CorsRegistry registry) {
    registry.addMapping("/**")
        .allowedOrigins(allowedOrigins)
        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
        .allowedHeaders("*")
        .exposedHeaders("X-Request-Id")
        .allowCredentials(true)
        .maxAge(3600);
  }
}
