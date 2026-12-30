package com.tourism.lodging.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 民宿/酒店（tour_lodging.t_homestay）。 */
@Data
@TableName("t_homestay")
public class Homestay {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    /** HOTEL 酒店 / HOMESTAY 民宿 / INN 客栈 */
    private String type;
    private Long merchantId;
    private String city;
    private String district;
    private String address;
    private BigDecimal lng;
    private BigDecimal lat;
    private String intro;
    private String facilities;
    private String coverUrl;
    private String images;
    private String phone;
    private String checkInTime;
    private String checkOutTime;
    private BigDecimal rating;
    private Integer status;
    private Integer sort;
    private String extJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
