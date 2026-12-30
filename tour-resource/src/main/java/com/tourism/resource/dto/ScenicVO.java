package com.tourism.resource.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 景区返回（用户端/管理端共用）。 */
@Data
public class ScenicVO {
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
    private BigDecimal rating;
    private Integer status;
    private Integer sort;
    /** 该景区下票种最低价（用户端列表展示“¥xx 起”） */
    private BigDecimal minPrice;
}
