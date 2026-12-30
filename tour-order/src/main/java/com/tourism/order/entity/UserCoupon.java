package com.tourism.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 用户优惠券（t_user_coupon）。 */
@Data
@TableName("t_user_coupon")
public class UserCoupon {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long templateId;
    private Long userId;
    /** 0 未使用 1 已使用 2 已过期 */
    private Integer status;
    private LocalDateTime expireTime;
    private LocalDateTime usedTime;
    private String orderNo;
    @TableField("ext_json")
    private String extJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;

    /** 冗余字段（来自模板），前端直接展示 */
    @TableField(exist = false)
    private String name;
    @TableField(exist = false)
    private String type;
    @TableField(exist = false)
    private BigDecimal faceValue;
    @TableField(exist = false)
    private BigDecimal threshold;
    @TableField(exist = false)
    private BigDecimal discount;
}
