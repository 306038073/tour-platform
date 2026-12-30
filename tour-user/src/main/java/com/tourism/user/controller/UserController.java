package com.tourism.user.controller;

import com.tourism.common.result.R;
import com.tourism.common.security.JwtProperties;
import com.tourism.common.security.JwtUtil;
import com.tourism.common.security.UserContext;
import com.tourism.user.dto.ChangePasswordRequest;
import com.tourism.user.dto.LoginRequest;
import com.tourism.user.dto.LoginResponse;
import com.tourism.user.dto.ProfileUpdateRequest;
import com.tourism.user.dto.RegisterRequest;
import com.tourism.user.dto.UserInfoVO;
import com.tourism.user.dto.WxLoginRequest;
import com.tourism.user.service.UserService;
import io.jsonwebtoken.Claims;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户账号相关接口（路径：/api/v1/user/...，统一经网关 8080 进入）。
 */
@RestController
@RequestMapping("/api/v1/user")
public class UserController {

    private final UserService userService;
    private final JwtProperties jwtProperties;

    public UserController(UserService userService, JwtProperties jwtProperties) {
        this.userService = userService;
        this.jwtProperties = jwtProperties;
    }

    /** 注册（注册即登录，直接返回 token） */
    @PostMapping("/register")
    public R<LoginResponse> register(@Valid @RequestBody RegisterRequest req) {
        return R.ok(userService.register(req));
    }

    /** 账密登录（用户名或手机号 + 密码）；连续输错 5 次锁定 15 分钟 */
    @PostMapping("/login")
    public R<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return R.ok(userService.login(req));
    }

    /** 微信小程序登录：code 换 openid（mock 模式或真实 jscode2session） */
    @PostMapping("/wx-login")
    public R<LoginResponse> wxLogin(@Valid @RequestBody WxLoginRequest req) {
        return R.ok(userService.wxLogin(req));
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

    /** 登出：把当前 token 拉黑 */
    @PostMapping("/logout")
    public R<Void> logout(@RequestHeader(value = "Authorization", required = false) String auth) {
        TokenParts tp = tokenParts(auth);
        if (tp != null) {
            userService.logout(tp.jti, tp.remainingSeconds);
        }
        return R.ok();
    }

    /** 修改密码（需要登录）；改完当前 token 作废 */
    @PutMapping("/password")
    public R<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req,
                                  @RequestHeader(value = "Authorization", required = false) String auth) {
        TokenParts tp = tokenParts(auth);
        userService.changePassword(UserContext.userId(), req,
                tp == null ? null : tp.jti, tp == null ? 0 : tp.remainingSeconds);
        return R.ok();
    }

    /** 可选：登录方式/偏好标签白名单，前端做下拉框时可直接拉 */
    @GetMapping("/options")
    public R<java.util.Map<String, Object>> options() {
        java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("tags", com.tourism.user.service.impl.UserServiceImpl.ALLOWED_TAGS);
        m.put("travelStyles", com.tourism.user.service.impl.UserServiceImpl.ALLOWED_STYLES);
        return R.ok(m);
    }

    // -------------------- token 小工具 --------------------

    private TokenParts tokenParts(String auth) {
        if (auth == null || !auth.startsWith("Bearer ")) {
            return null;
        }
        try {
            Claims c = JwtUtil.parse(jwtProperties.getSecret(), jwtProperties.getIssuer(), auth.substring(7).trim());
            long remaining = c.getExpiration() == null ? 0
                    : Math.max(0, (c.getExpiration().getTime() - System.currentTimeMillis()) / 1000);
            return new TokenParts(c.getId(), remaining);
        } catch (Exception e) {
            return null;
        }
    }

    private record TokenParts(String jti, long remainingSeconds) {
    }
}
