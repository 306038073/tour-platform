package com.tourism.user.service;

import com.tourism.user.dto.AdminLoginResponse;
import com.tourism.user.dto.LoginRequest;

/**
 * 管理员认证（M1）：管理员登录签 ADMIN token。
 * 后续可加：管理员改密、角色权限细分（SUPER_ADMIN/SCENIC_ADMIN/OPERATOR）。
 */
public interface AdminAuthService {

    /** 管理员账密登录，返回 role=ADMIN 的 JWT */
    AdminLoginResponse login(LoginRequest req);
}
