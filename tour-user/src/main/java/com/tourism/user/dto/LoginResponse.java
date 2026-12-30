package com.tourism.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 登录/注册成功返回：token + 用户基础信息（不含密码）。 */
@Data
@AllArgsConstructor
public class LoginResponse {

    private String token;
    private Long userId;
    private String username;
    private String nickname;
    private String avatar;
}
