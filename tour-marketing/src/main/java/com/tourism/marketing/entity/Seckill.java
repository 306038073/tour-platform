package com.tourism.marketing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 限时秒杀（t_seckill）。 */
@Data
@TableName("t_seckill")
public class Seckill {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private Long ticketTypeId;
    private BigDecimal seckillPrice;
    private Integer totalStock;
    private Integer sold;
    private Integer perUser;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;
    @TableField("ext_json")
    private String extJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;
}
