package com.tourism.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 美食套餐 */
@Data
@TableName("t_food_package")
public class FoodPackage {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long shopId;
    private String name;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private String content;
    private Integer stockDaily;
    private Integer status;
    private String extJson;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
