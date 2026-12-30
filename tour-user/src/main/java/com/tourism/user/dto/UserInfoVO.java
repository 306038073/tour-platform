package com.tourism.user.dto;

import lombok.Data;

/** 当前用户信息（GET /me 的返回）：账号 + 资料 + 会员等级。 */
@Data
public class UserInfoVO {

    private Long id;
    private String username;
    private String phone;
    private String nickname;
    private String avatar;
    private Integer gender;

    /** 会员等级（1普通 2银卡 3金卡 4黑金） */
    private Integer memberLevel;
    /** 会员等级中文名 */
    private String memberLevelName;
    /** 当前积分余额 */
    private Integer points;

    // ---- 资料 ----
    private String realName;
    private String birthday;
    private String city;
    private String travelStyle;
    /** 偏好标签（JSON 数组字符串） */
    private String tags;
}
