package com.tourism.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 注册请求：用户名 + 密码（可选手机号）。 */
@Data
public class RegisterRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度 3~20")
    @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "用户名只能是字母、数字、下划线")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度 6~32")
    private String password;

    @Size(max = 20, message = "手机号过长")
    private String phone;

    @Size(max = 50, message = "昵称过长")
    private String nickname;
}
