package com.tourism.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 商户（美食/住宿/旅行社等入驻） */
@Data
@TableName("t_merchant")
public class Merchant {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String type;
    private Long ownerUserId;
    private String contactName;
    private String contactPhone;
    private String city;
    private String address;
    private BigDecimal lng;
    private BigDecimal lat;
    private String intro;
    private String licenseUrl;
    private Integer status;
    private String auditRemark;
    private String extJson;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
