package com.tourism.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 退款申请（t_refund）。 */
@Data
@TableName("t_refund")
public class Refund {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String refundNo;
    private String orderNo;
    private Long userId;
    private BigDecimal amount;
    private String reason;
    private Integer status;
    private String auditBy;
    private LocalDateTime auditTime;
    private String auditRemark;
    @TableField("ext_json")
    private String extJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;

    @TableField(exist = false)
    private String statusLabel;
}
