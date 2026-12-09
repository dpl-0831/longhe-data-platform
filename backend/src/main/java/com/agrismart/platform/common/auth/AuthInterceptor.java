package com.agrismart.platform.common.auth;

import com.agrismart.platform.auth.security.JwtTokenProvider;
import com.agrismart.platform.auth.security.JwtTokenProvider.TokenPayload;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 接口鉴权拦截器。
 *
 * <p>校验请求头 Authorization: Bearer {token}，解析成功后将用户 id、用户名与角色
 * 写入请求属性，供控制器按当前登录用户过滤数据。缺失或格式错误的令牌返回 40100，
 * 过期返回 40102，签名或载荷非法返回 40103；令牌已退出登录或改密撤销返回 40100。
 * 验签通过后按 {@link AuthorizationRules} 校验角色权限，越权返回 40300。
 * 跨域预检（OPTIONS）请求不携带令牌，直接放行。</p>
 */
public class AuthInterceptor implements HandlerInterceptor {

  /** 当前登录用户 id 的请求属性名 */
  public static final String ATTR_USER_ID = "authUserId";

  /** 当前登录用户名的请求属性名 */
  public static final String ATTR_USERNAME = "authUsername";

  /** 当前登录角色编码的请求属性名 */
  public static final String ATTR_ROLE = "authRole";

  /** 免登录公开接口前缀：消费者扫码溯源 */
  public static final String PUBLIC_PREFIX = "/v1/public/";

  private static final String AUTHORIZATION_HEADER = "Authorization";
  private static final String BEARER_PREFIX = "Bearer ";

  private final JwtTokenProvider jwtTokenProvider;
  private final TokenBlacklistService tokenBlacklistService;

  public AuthInterceptor(JwtTokenProvider jwtTokenProvider,
      TokenBlacklistService tokenBlacklistService) {
    this.jwtTokenProvider = jwtTokenProvider;
    this.tokenBlacklistService = tokenBlacklistService;
  }

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
      Object handler) {
    if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
      return true;
    }
    if (isPublicPath(request)) {
      return true;
    }

    String header = request.getHeader(AUTHORIZATION_HEADER);
    if (header == null || !header.startsWith(BEARER_PREFIX)) {
      throw new BusinessException(ErrorCode.UNAUTHORIZED);
    }
    String token = header.substring(BEARER_PREFIX.length()).trim();
    if (token.isEmpty()) {
      throw new BusinessException(ErrorCode.UNAUTHORIZED);
    }
    if (tokenBlacklistService.isRevoked(token)) {
      throw new BusinessException(ErrorCode.UNAUTHORIZED);
    }

    TokenPayload payload = jwtTokenProvider.parseToken(token);
    request.setAttribute(ATTR_USER_ID, payload.userId());
    request.setAttribute(ATTR_USERNAME, payload.username());
    request.setAttribute(ATTR_ROLE, payload.role());

    AuthorizationRules.check(request.getMethod(), request.getRequestURI(), payload.role());
    return true;
  }

  /**
   * 判断是否为免登录公开接口。
   *
   * <p>消费者扫码溯源页无需令牌，跳过验签与角色校验。</p>
   *
   * @param request 当前请求
   * @return true 表示免登录
   */
  private boolean isPublicPath(HttpServletRequest request) {
    String uri = request.getRequestURI();
    String context = request.getContextPath();
    String path = (context != null && !context.isEmpty() && uri.startsWith(context))
        ? uri.substring(context.length())
        : uri;
    return path.startsWith(PUBLIC_PREFIX);
  }
}
