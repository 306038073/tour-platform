package com.tourism.order.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 内部接口保护：路径以 /internal/ 开头的接口只允许带正确 X-Internal-Token 的调用方（服务间 Feign）。
 * 网关不转发 /internal 路径，外部即使知道密钥也进不来；这里再校验一次，防止有人绕过网关直连 8104。
 */
@Component
public class InternalTokenFilter extends OncePerRequestFilter {

    @Value("${order.internal-token:tour-internal-dev-2026}")
    private String internalToken;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path.startsWith("/internal/") || path.startsWith("/error")) {
            String token = request.getHeader("X-Internal-Token");
            if (!internalToken.equals(token)) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json;charset=UTF-8");
                response.getOutputStream().write("{\"code\":403,\"message\":\"内部接口禁止外部访问\",\"data\":null}".getBytes(StandardCharsets.UTF_8));
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
