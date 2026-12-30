package com.tourism.marketing.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 活动位/运营内容（t_activity_banner）。 */
@Data
@TableName("t_activity_banner")
public class ActivityBanner {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String subtitle;
    private String imageUrl;
    private String linkUrl;
    private String position;
    private Integer sort;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;
    @TableField("ext_json")
    private String extJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;
}
