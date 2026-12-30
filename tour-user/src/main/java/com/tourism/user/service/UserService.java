package com.tourism.user.service;

import com.tourism.user.dto.ChangePasswordRequest;
import com.tourism.user.dto.LoginRequest;
import com.tourism.user.dto.LoginResponse;
import com.tourism.user.dto.ProfileUpdateRequest;
import com.tourism.user.dto.RegisterRequest;
import com.tourism.user.dto.UserInfoVO;
import com.tourism.user.dto.WxLoginRequest;

/**
 * 用户核心服务接口。后续要加“短信验证码”等新登录方式，就在这个接口里加方法，
 * 调用方只依赖接口（ADR-006 / ADR-009 可扩展性）。
 */
public interface UserService {

    /** 注册，成功直接返回 token（注册即登录） */
    LoginResponse register(RegisterRequest req);

    /** 账密登录（用户名或手机号） */
    LoginResponse login(LoginRequest req);

    /** 微信小程序登录：code → openid → 查/建用户 → 返回 token */
    LoginResponse wxLogin(WxLoginRequest req);

    /** 当前登录用户信息（含资料与会员等级） */
    UserInfoVO me(Long userId);

    /** 更新资料/偏好（只改传入的字段） */
    UserInfoVO updateProfile(Long userId, ProfileUpdateRequest req);

    /** 登出：把当前 token 的 jti 拉黑 */
    void logout(String jti, long remainingSeconds);

    /** 修改密码：校验原密码，改完把当前 token 拉黑（要求重新登录） */
    void changePassword(Long userId, ChangePasswordRequest req, String jti, long remainingSeconds);
}
