package com.tourism.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 游记/攻略（t_travel_note）。status：0 待审核 1 已通过 2 已驳回 3 已下线 */
@Data
@TableName("t_travel_note")
public class TravelNote {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String type;
    private Long userId;
    private String title;
    private String coverUrl;
    private String summary;
    private String content;
    private String images;
    private Long scenicId;
    private Long spotId;
    private String tags;
    private Integer days;
    private Integer status;
    private String rejectReason;
    private Integer viewCount;
    private Integer likeCount;
    private Integer favoriteCount;
    private Integer commentCount;
    @TableField("ext_json")
    private String extJson;
    private Long createBy;
    private LocalDateTime createTime;
    private Long updateBy;
    private LocalDateTime updateTime;
    private Integer deleted;

    @TableField(exist = false)
    private String statusLabel;
    @TableField(exist = false)
    private String authorName;
    @TableField(exist = false)
    private Boolean liked;
}
