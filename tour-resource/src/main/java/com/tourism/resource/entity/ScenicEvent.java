package com.tourism.resource.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 景点活动（演唱会/烟花秀/节庆） */
@Data
@TableName("t_scenic_event")
public class ScenicEvent {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long scenicId;
    private Long spotId;
    private String title;
    private String type;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String location;
    private String priceInfo;
    private String coverUrl;
    private String description;
    private Integer status;
    private String extJson;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
