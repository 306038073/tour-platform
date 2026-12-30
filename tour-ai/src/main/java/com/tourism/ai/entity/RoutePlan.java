package com.tourism.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 可保存/分享的 AI 行程（t_route_plan）。 */
@Data
@TableName("t_route_plan")
public class RoutePlan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String planNo;
    private Long userId;
    private String city;
    private Integer days;
    private String title;
    @TableField("plan_json")
    private String planJson;
    private String summary;
    private Integer isPublic;
    private Integer useCount;
    private String extJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;
}
