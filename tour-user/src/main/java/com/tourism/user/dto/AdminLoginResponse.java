package com.tourism.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 管理员登录返回：token（role=ADMIN 的 JWT）+ 管理员基本信息（不含密码）。 */
@Data
@AllArgsConstructor
public class AdminLoginResponse {

    private String token;
    private Long adminId;
    private String username;
    private String realName;
    /** SUPER_ADMIN / SCENIC_ADMIN / OPERATOR */
    private String role;
    /** 可管理景区ID列表（逗号分隔，空=全部） */
    private String scenicIds;
}
