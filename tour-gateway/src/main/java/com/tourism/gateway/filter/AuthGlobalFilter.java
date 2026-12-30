package com.tourism.gateway.filter;

import com.tourism.common.security.JwtProperties;
import com.tourism.common.security.JwtUtil;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 网关统一鉴权过滤器（ADR-001）：
 *
 * <ol>
 *   <li>白名单路径直接放行（登录/注册/健康检查/公开只读查询等）</li>
 *   <li>其余请求必须有 Authorization: Bearer &lt;JWT&gt;，验签失败/过期 → 401</li>
 *   <li>验签通过 → 把用户身份写入 X-User-Id / X-User-Role / X-User-Type 透传给下游</li>
 *   <li><b>先剥掉外部请求自带的这三个头</b>，防止伪造身份绕过网关</li>
 *   <li>管理端接口（路径含 /admin/ 或 /api/v1/admin/）需要角色 ADMIN，否则 403</li>
 * </ol>
 *
 * <p>下游服务只读网关注入的头，自己不再验 token（UserContextInterceptor 负责恢复身份）。
 * 网关校验用到的 secret/issuer 与用户服务签发时一致（同一份配置：tour.jwt.*）。
 */
@Component
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(AuthGlobalFilter.class);

    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USER_ROLE = "X-User-Role";
    public static final String HEADER_USER_TYPE = "X-User-Type";

    /** 需要登录、但不需要管理员角色的业务前缀（其余非白名单路径也不放行） */
    private static final List<Pattern> ADMIN_PATH = List.of(
            Pattern.compile("^/api/v1/admin/.*"),
            Pattern.compile("^/api/v1/[a-z]+/admin/.*"),
            Pattern.compile("^/api/v1/[a-z]+/.+/admin(/.*)?$")
    );

    // 读取和签发使用同一份配置（JwtProperties 由 @EnableConfigurationProperties 注册在网关启动类）
    private final JwtProperties jwtProperties;

    @Value("${gateway.auth.whitelist.resource:true}")
    private boolean resourceReadPublic;

    /** 登出/改密后 token 的 jti 黑名单（Redis key = tour:jwt:black:{jti}）。Redis 不可用时降级放行（只记日志），不拖垮网关 */
    @Autowired(required = false)
    private StringRedisTemplate redisTemplate;

    public AuthGlobalFilter(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest req = exchange.getRequest();
        String path = req.getURI().getPath();
        String method = req.getMethod() == null ? "GET" : req.getMethod().name().toUpperCase();

        // 1) 白名单：直接放行（也要剥掉伪造的身份头）
        if (isWhitelisted(method, path)) {
            return chain.filter(exchange.mutate().request(buildRequest(req, null, null, null)).build());
        }

        // 2) 取 token
        String auth = req.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (auth == null || !auth.startsWith("Bearer ")) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, 401, "未登录或登录已过期");
        }
        String token = auth.substring(7).trim();
        Claims claims;
        try {
            claims = JwtUtil.parse(jwtProperties.getSecret(), jwtProperties.getIssuer(), token);
        } catch (Exception e) {
            log.debug("JWT 校验失败 path={} reason={}", path, e.getMessage());
            return reject(exchange, HttpStatus.UNAUTHORIZED, 401, "登录已过期，请重新登录");
        }
        String userId = claims.getSubject();
        String role = claims.get("role", String.class);
        String type = claims.get("typ", String.class);
        if (userId == null || role == null) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, 401, "登录凭证无效");
        }
        // 2.5) 登出/改密拉黑检查（jti）
        if (isBlacklisted(claims.getId())) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, 401, "登录已失效，请重新登录");
        }

        // 3) 管理端接口必须是 ADMIN
        if (isAdminPath(path) && !JwtUtil.ROLE_ADMIN.equals(role)) {
            return reject(exchange, HttpStatus.FORBIDDEN, 403, "无权限执行该操作");
        }

        // 4) 剥掉外部伪造的头，再写入可信身份
        return chain.filter(exchange.mutate().request(buildRequest(req, userId, role, type)).build());
    }

    /**
     * 构造发往下游的请求：无条件删掉客户端可能伪造的三个身份头；
     * 如果传了 userId（已登录），再写入可信值。其它头（含 Content-Length）原样保留。
     */
    private static ServerHttpRequest buildRequest(ServerHttpRequest req, String userId, String role, String type) {
        return req.mutate().headers(h -> {
            h.remove(HEADER_USER_ID);
            h.remove(HEADER_USER_ROLE);
            h.remove(HEADER_USER_TYPE);
            if (userId != null) {
                h.set(HEADER_USER_ID, userId);
                h.set(HEADER_USER_ROLE, role);
                h.set(HEADER_USER_TYPE, type == null ? "" : type);
            }
        }).build();
    }

    private boolean isBlacklisted(String jti) {
        if (jti == null || jti.isBlank() || redisTemplate == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey("tour:jwt:black:" + jti));
        } catch (Exception e) {
            log.warn("校验 token 黑名单失败（Redis 不可用？），本次按未拉黑处理: {}", e.getMessage());
            return false;
        }
    }

    private static boolean isAdminPath(String path) {
        for (Pattern p : ADMIN_PATH) {
            if (p.matcher(path).matches()) {
                return true;
            }
        }
        return false;
    }

    /** 白名单：公开只读接口（GET）不需要登录；写操作一律要登录 */
    private boolean isWhitelisted(String method, String path) {
        boolean getOrOptions = "GET".equals(method) || "OPTIONS".equals(method);

        // 完全公开（无需登录，方法不限）
        if (path.equals("/api/v1/user/register") || path.equals("/api/v1/user/login")
                || path.equals("/api/v1/user/wx-login") || path.matches("^/api/v1/[a-z]+/admin/login$")
                || path.matches("^/api/v1/[a-z]+/ping$") || path.equals("/api/v1/ai/plan") || path.equals("/api/v1/ai/status") || path.equals("/api/v1/ai/guide/0") || path.matches("^/api/v1/ai/guide/\\d+$") || path.equals("/api/v1/ai/knowledge") || path.equals("/api/v1/ai/plan/public") || path.matches("^/api/v1/ai/plan/PLAN-[A-Z0-9]+$") || path.matches("^/api/v1/ai/plan/PLAN-[A-Z0-9]+/copy$") || path.equals("/api/v1/user/options") || path.equals("/") || path.equals("/index.html") || path.equals("/explore.html") || path.equals("/admin.html") || path.equals("/trip.html")
                || path.startsWith("/actuator/") || path.startsWith("/doc.html")
                || path.startsWith("/webjars/") || path.startsWith("/v3/api-docs")) {
            return true;
        }
        if (!getOrOptions) {
            // 所有写操作都要登录（白名单里只有注册/登录这类 POST，上面已单独放行）
            return false;
        }
        // 公开只读查询（游客可看）
        if (resourceReadPublic && (path.matches("^/api/v1/resource/(scenic|spot|event|ticket|stock|food)(/[^/]+)*$"))) {
            return true;
        }
        return path.matches("^/api/v1/lodging/(homestay|room|calendar).*")
                || path.matches("^/api/v1/content/(note|guide|review|comment)(/[^/]+)?$")
                || path.equals("/api/v1/order/coupon/available")
                || path.matches("^/api/v1/marketing/(promotion|seckill|groupbuy|banner)$")
                || path.matches("^/api/v1/marketing/groupbuy/\\d+/teams$")
                || path.matches("^/api/v1/marketing/team/\\d+$");
    }

    /** 返回统一响应体的 401/403，避免前端按 code 判断时解析失败 */
    private static Mono<Void> reject(ServerWebExchange exchange, HttpStatus status, int code, String message) {
        ServerHttpResponse resp = exchange.getResponse();
        resp.setStatusCode(status);
        resp.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"code\":" + code + ",\"message\":\"" + message + "\",\"data\":null}";
        DataBuffer buf = resp.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return resp.writeWith(Mono.just(buf));
    }

    @Override
    public int getOrder() {
        // 尽早执行：在路由转发/过滤器之前完成鉴权和身份注入
        return -100;
    }
}
