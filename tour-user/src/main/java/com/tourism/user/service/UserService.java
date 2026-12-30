package com.tourism.user.service;

import com.tourism.user.dto.LoginRequest;
import com.tourism.user.dto.LoginResponse;
import com.tourism.user.dto.ProfileUpdateRequest;
import com.tourism.user.dto.RegisterRequest;
import com.tourism.user.dto.UserInfoVO;

/**
 * 用户核心服务接口。后续要加“微信登录/短信验证码”等新登录方式，就在这个接口里加方法，
 * 调用方只依赖接口（ADR-006 / ADR-009 可扩展性）。
 */
public interface UserService {

    /** 注册，成功直接返回 token（注册即登录） */
    LoginResponse register(RegisterRequest req);

    /** 账密登录（用户名或手机号） */
    LoginResponse login(LoginRequest req);

    /** 当前登录用户信息（含资料与会员等级） */
    UserInfoVO me(Long userId);

    /** 更新资料/偏好（只改传入的字段） */
    UserInfoVO updateProfile(Long userId, ProfileUpdateRequest req);
}
