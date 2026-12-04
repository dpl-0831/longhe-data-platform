package com.agrismart.platform.common.log;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 接口请求标识与访问日志过滤器。
 *
 * <p>为每次请求生成唯一 requestId（优先复用调用方传入的 X-Request-Id），
 * 写入 MDC 与响应头，并记录请求开始、结束时间、耗时与状态码；
 * 业务日志通过同一 requestId 串联，便于问题排查。</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

  /** 请求标识请求头 / 响应头名称 */
  public static final String REQUEST_ID_HEADER = "X-Request-Id";

  /** 日志上下文键名，与 application.yml 中的 %X{requestId} 对应 */
  public static final String REQUEST_ID_MDC_KEY = "requestId";

  private static final Logger log = LoggerFactory.getLogger(RequestIdFilter.class);

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {
    String requestId = request.getHeader(REQUEST_ID_HEADER);
    if (!StringUtils.hasText(requestId)) {
      requestId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    MDC.put(REQUEST_ID_MDC_KEY, requestId);
    response.setHeader(REQUEST_ID_HEADER, requestId);
    long startTime = System.currentTimeMillis();
    log.info("接口请求开始 method={} uri={} clientIp={}",
        request.getMethod(), request.getRequestURI(), resolveClientIp(request));

    try {
      filterChain.doFilter(request, response);
    } finally {
      log.info("接口请求结束 method={} uri={} status={} cost={}ms",
          request.getMethod(), request.getRequestURI(), response.getStatus(),
          System.currentTimeMillis() - startTime);
      MDC.remove(REQUEST_ID_MDC_KEY);
    }
  }

  /**
   * 解析客户端 IP：网关/代理场景优先取 X-Forwarded-For 首个地址。
   */
  private String resolveClientIp(HttpServletRequest request) {
    String forwardedFor = request.getHeader("X-Forwarded-For");
    if (StringUtils.hasText(forwardedFor)) {
      return forwardedFor.split(",")[0].trim();
    }
    return request.getRemoteAddr();
  }
}
