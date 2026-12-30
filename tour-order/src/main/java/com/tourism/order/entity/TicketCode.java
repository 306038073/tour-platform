package com.tourism.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 电子票核销码（t_ticket_code）。 */
@Data
@TableName("t_ticket_code")
public class TicketCode {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String orderNo;
    private Long orderItemId;
    private Long ticketTypeId;
    private String ticketName;
    private LocalDate useDate;
    private String slot;
    private Integer status;
    private LocalDateTime verifyTime;
    private String verifyBy;
    @TableField("ext_json")
    private String extJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;

    @TableField(exist = false)
    private String statusLabel;
}
