package com.tourism.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 订单主表（t_order）。 */
@Data
@TableName("t_order")
public class Order {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long userId;
    private String orderType;
    private Long bizId;
    private String bizName;
    private Long scenicId;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payAmount;
    /** 0 待支付 1 已支付 2 已核销 3 已退款 4 已取消 */
    private Integer status;
    /** 0 待支付 1 已支付 2 已退款 */
    private Integer payStatus;
    private LocalDateTime payTime;
    private LocalDateTime expireTime;
    private Long couponId;
    private String remark;
    private String contactName;
    private String contactPhone;
    @TableField("ext_json")
    private String extJson;
    private Long createBy;
    private LocalDateTime createTime;
    private Long updateBy;
    private LocalDateTime updateTime;
    private Integer deleted;

    @TableField(exist = false)
    private String statusLabel;
    @TableField(exist = false)
    private String payStatusLabel;
}
