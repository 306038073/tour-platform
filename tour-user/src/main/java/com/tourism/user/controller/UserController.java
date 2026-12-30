package com.tourism.user.controller;

import com.tourism.common.result.R;
import com.tourism.common.security.UserContext;
import com.tourism.user.dto.LoginRequest;
import com.tourism.user.dto.LoginResponse;
import com.tourism.user.dto.ProfileUpdateRequest;
import com.tourism.user.dto.RegisterRequest;
import com.tourism.user.dto.UserInfoVO;
import com.tourism.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户账号相关接口（路径：/api/v1/user/...，统一经网关 8080 进入）。
 */
@RestController
@RequestMapping("/api/v1/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /** 注册（注册即登录，直接返回 token） */
    @PostMapping("/register")
    public R<LoginResponse> register(@Valid @RequestBody RegisterRequest req) {
        return R.ok(userService.register(req));
    }

    /** 账密登录（用户名或手机号 + 密码） */
    @PostMapping("/login")
    public R<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return R.ok(userService.login(req));
    }

    /** 当前用户信息（需要登录，身份由网关透传） */
    @GetMapping("/me")
    public R<UserInfoVO> me() {
        return R.ok(userService.me(UserContext.userId()));
    }

    /** 更新资料与偏好（需要登录） */
    @PutMapping("/profile")
    public R<UserInfoVO> updateProfile(@Valid @RequestBody ProfileUpdateRequest req) {
        return R.ok(userService.updateProfile(UserContext.userId(), req));
    }
}
