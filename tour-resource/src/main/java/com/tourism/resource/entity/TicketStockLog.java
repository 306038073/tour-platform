package com.tourism.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 库存流水（预扣/释放/确认） */
@Data
@TableName("t_ticket_stock_log")
public class TicketStockLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long stockId;
    private Long ticketTypeId;
    private String changeType;
    private Integer delta;
    private String orderNo;
    private String operator;
    private String remark;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
