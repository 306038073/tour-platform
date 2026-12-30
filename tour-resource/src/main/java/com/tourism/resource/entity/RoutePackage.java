package com.tourism.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 路线套餐 */
@Data
@TableName("t_route_package")
public class RoutePackage {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long scenicId;
    private String name;
    private String city;
    private Integer days;
    private BigDecimal price;
    private String intro;
    private Integer status;
    private String extJson;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
