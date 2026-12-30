package com.tourism.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 支付流水（t_payment_flow）。 */
@Data
@TableName("t_payment_flow")
public class PaymentFlow {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String flowNo;
    private String orderNo;
    private Long userId;
    private String channel;
    private BigDecimal amount;
    private Integer status;
    private LocalDateTime payTime;
    private String transactionId;
    @TableField("ext_json")
    private String extJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;
}
