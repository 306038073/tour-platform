package com.tourism.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 景点（景区下具体景点；详情一站式：历史/看点/消费参考） */
@Data
@TableName("t_scenic_spot")
public class ScenicSpot {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long scenicId;
    private String name;
    private String address;
    private BigDecimal lng;
    private BigDecimal lat;
    private String coverUrl;
    private String images;
    private String history;
    private String highlights;
    private String costRef;
    private String openTime;
    private String phone;
    private Integer durationMin;
    private BigDecimal rating;
    private Integer status;
    private Integer sort;
    private String extJson;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
