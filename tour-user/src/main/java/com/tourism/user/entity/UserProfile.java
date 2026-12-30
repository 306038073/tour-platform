package com.tourism.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户资料与旅行偏好（tour_user.t_user_profile，1 用户 1 行）。
 */
@Data
@TableName("t_user_profile")
public class UserProfile {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String realName;

    private LocalDate birthday;

    /** 常驻城市 */
    private String city;

    /** 旅行风格：穷游/舒适/深度 */
    private String travelStyle;

    /** 偏好标签 JSON 数组，如 ["历史","美食","亲子"] */
    private String tags;

    private java.math.BigDecimal budgetMin;

    private java.math.BigDecimal budgetMax;

    private String extJson;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
