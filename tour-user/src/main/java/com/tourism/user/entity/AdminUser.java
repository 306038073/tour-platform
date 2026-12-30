package com.tourism.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理员账号（tour_admin.t_admin_user）。
 * 该表在 tour_admin 库：同一个 MySQL 账号有权限，表名写成“库名.表名”跨库访问，不额外配数据源（ADR-009 不引入新依赖）。
 */
@Data
@TableName("tour_admin.t_admin_user")
public class AdminUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String realName;

    /** SUPER_ADMIN 超级管理员 / SCENIC_ADMIN 景区管理员 / OPERATOR 运营 */
    private String role;

    /** 可管理景区ID列表，逗号分隔；空=全部 */
    private String scenicIds;

    /** 1正常 0禁用 */
    private Integer status;

    private LocalDateTime lastLoginTime;

    private String extJson;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
