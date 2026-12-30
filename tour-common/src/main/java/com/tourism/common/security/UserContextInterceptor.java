package com.tourism.common.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 下游服务拦截器：从网关注入的 X-User-Id 等请求头恢复当前用户身份到 UserContext，
 * 请求结束后清理 ThreadLocal（避免线程池复用串用户）。
 */
public class UserContextInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String id = request.getHeader(UserContext.HEADER_USER_ID);
        String role = request.getHeader(UserContext.HEADER_USER_ROLE);
        String type = request.getHeader(UserContext.HEADER_USER_TYPE);
        if (id != null && !id.isBlank()) {
            try {
                UserContext.set(Long.parseLong(id.trim()), role == null ? UserContext.ROLE_USER : role, type);
            } catch (NumberFormatException ignored) {
                // 请求头不合法就当未登录处理，绝不抛 500
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
