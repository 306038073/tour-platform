package com.tourism.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 微信小程序登录请求：code 为 wx.login() 返回的临时凭证。 */
@Data
public class WxLoginRequest {
    @NotBlank(message = "code 不能为空")
    private String code;
    /** 可选：用户昵称（新版 wx.getUserProfile 已不返回昵称，由前端让用户填写） */
    private String nickname;
    /** 可选：头像 URL */
    private String avatar;
}
