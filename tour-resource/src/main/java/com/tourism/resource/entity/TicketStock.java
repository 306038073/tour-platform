package com.tourism.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 票种分时库存 */
@Data
@TableName("t_ticket_stock")
public class TicketStock {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long ticketTypeId;
    private LocalDate stockDate;
    private String slot;
    private String slotName;
    private Integer total;
    private Integer sold;
    private BigDecimal price;
    private Integer version;
    private String extJson;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
