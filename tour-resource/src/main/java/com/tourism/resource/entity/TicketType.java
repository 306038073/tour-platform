package com.tourism.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 票种（成人票/儿童票/联票…） */
@Data
@TableName("t_ticket_type")
public class TicketType {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long scenicId;
    private String name;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer stockDaily;
    private Integer stockMode;
    private Integer maxPerOrder;
    private Integer validDays;
    private LocalDateTime saleStart;
    private LocalDateTime saleEnd;
    private String refundRule;
    private String useTime;
    private Integer status;
    private Integer sort;
    private String extJson;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
