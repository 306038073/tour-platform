package com.tourism.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 景区（tour_resource.t_scenic） */
@Data
@TableName("t_scenic")
public class Scenic {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String city;
    private String district;
    private String address;
    private BigDecimal lng;
    private BigDecimal lat;
    private String level;
    private String intro;
    private String openTime;
    private String phone;
    private String coverUrl;
    private String images;
    private BigDecimal rating;
    private Integer status;
    private Integer sort;
    private String extJson;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
