package com.tourism.common.security;

/**
 * 当前登录用户身份（由网关校验 token 后，通过请求头 X-User-Id / X-User-Role 透传给下游服务）。
 * 下游服务控制器里直接用 UserContext.userId() 取当前用户，不用自己解析 token。
 */
public final class UserContext {

    private UserContext() {
    }

    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USER_ROLE = "X-User-Role";
    public static final String HEADER_USER_TYPE = "X-User-Type";

    private static final ThreadLocal<Identity> HOLDER = new ThreadLocal<>();

    public static void set(Long userId, String role, String type) {
        HOLDER.set(new Identity(userId, role, type));
    }

    public static Long userId() {
        Identity i = HOLDER.get();
        return i == null ? null : i.userId;
    }

    public static String role() {
        Identity i = HOLDER.get();
        return i == null ? null : i.role;
    }

    public static String type() {
        Identity i = HOLDER.get();
        return i == null ? null : i.type;
    }

    public static boolean isAdmin() {
        return ROLE_ADMIN.equals(role());
    }

    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";

    public static void clear() {
        HOLDER.remove();
    }

    public static final class Identity {
        private final Long userId;
        private final String role;
        private final String type;

        public Identity(Long userId, String role, String type) {
            this.userId = userId;
            this.role = role;
            this.type = type;
        }

        public Long getUserId() {
            return userId;
        }

        public String getRole() {
            return role;
        }

        public String getType() {
            return type;
        }
    }
}
