package com.tourism.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.common.security.JwtProperties;
import com.tourism.common.security.JwtUtil;
import com.tourism.user.dto.AdminLoginResponse;
import com.tourism.user.dto.LoginRequest;
import com.tourism.user.entity.AdminUser;
import com.tourism.user.mapper.AdminUserMapper;
import com.tourism.user.service.AdminAuthService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 管理员登录实现：校验 t_admin_user 的账号 + BCrypt 密码，签发 role=ADMIN 的 JWT。
 * 错误提示与普通用户一致，不暴露“账号是否存在”。
 */
@Service
public class AdminAuthServiceImpl implements AdminAuthService {

    /** 管理员域错误码段：2xxxx */
    public static final int ERR_ADMIN_BAD_CREDENTIALS = 20001;
    public static final int ERR_ADMIN_DISABLED = 20002;

    private final AdminUserMapper adminUserMapper;
    private final JwtProperties jwtProperties;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AdminAuthServiceImpl(AdminUserMapper adminUserMapper, JwtProperties jwtProperties) {
        this.adminUserMapper = adminUserMapper;
        this.jwtProperties = jwtProperties;
    }

    @Override
    public AdminLoginResponse login(LoginRequest req) {
        String account = req.getUsername() == null ? "" : req.getUsername().trim();
        AdminUser a = adminUserMapper.selectOne(new LambdaQueryWrapper<AdminUser>()
                .eq(AdminUser::getUsername, account)
                .last("LIMIT 1"));
        if (a == null || a.getPassword() == null || !passwordEncoder.matches(req.getPassword(), a.getPassword())) {
            throw new BizException(ERR_ADMIN_BAD_CREDENTIALS, "管理员账号或密码错误");
        }
        if (a.getStatus() != null && a.getStatus() == 0) {
            throw new BizException(ERR_ADMIN_DISABLED, "管理员账号已被禁用");
        }
        AdminUser upd = new AdminUser();
        upd.setId(a.getId());
        upd.setLastLoginTime(LocalDateTime.now());
        adminUserMapper.updateById(upd);

        // 签名角色固定 ADMIN（细分角色放 claims 里的 arole，后续做景区管理员隔离时用）
        String token = JwtUtil.issue(jwtProperties.getSecret(), jwtProperties.getIssuer(),
                a.getId(), JwtUtil.ROLE_ADMIN, JwtUtil.TYPE_ADMIN, jwtProperties.getExpireSeconds());
        return new AdminLoginResponse(token, a.getId(), a.getUsername(), a.getRealName(),
                a.getRole(), a.getScenicIds());
    }
}
