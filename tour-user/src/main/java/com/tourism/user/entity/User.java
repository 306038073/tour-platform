package com.tourism.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户账号（tour_user.t_user）。
 * 密码字段只存 BCrypt 密文，任何接口都不会把它返给前端。
 */
@Data
@TableName("t_user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户名（登录用，唯一） */
    private String username;

    /** 手机号（可空，微信登录可能没有） */
    private String phone;

    /** BCrypt 密文 */
    private String password;

    private String nickname;

    private String avatar;

    /** 0未知 1男 2女 */
    private Integer gender;

    /** 1正常 0禁用 */
    private Integer status;

    private String wxOpenid;

    private LocalDateTime lastLoginTime;

    private String extJson;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
