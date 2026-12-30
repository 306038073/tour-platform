package com.tourism.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 美食店铺 */
@Data
@TableName("t_food_shop")
public class FoodShop {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String city;
    private String address;
    private BigDecimal lng;
    private BigDecimal lat;
    private BigDecimal avgPrice;
    private String signature;
    private String tags;
    private String intro;
    private String coverUrl;
    private String phone;
    private String openTime;
    private BigDecimal rating;
    private Integer status;
    private String extJson;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
