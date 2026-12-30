package com.tourism.marketing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 拼团活动（t_groupbuy）。 */
@Data
@TableName("t_groupbuy")
public class Groupbuy {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private Long ticketTypeId;
    private BigDecimal groupPrice;
    private Integer groupSize;
    private Integer validMinutes;
    private Integer totalStock;
    private Integer sold;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;
    @TableField("ext_json")
    private String extJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;
}
