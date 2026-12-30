package com.tourism.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 登录请求：账号可以是用户名或手机号。 */
@Data
public class LoginRequest {

    @NotBlank(message = "账号不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;
}
