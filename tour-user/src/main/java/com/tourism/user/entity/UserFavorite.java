package com.tourism.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户收藏（tour_user.t_user_favorite）：通用收藏，任何实体都能收藏。
 */
@Data
@TableName("t_user_favorite")
public class UserFavorite {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 收藏类型：spot景点 / guide攻略 / note游记 / homestay民宿 / pack团购 */
    private String targetType;

    /** 目标ID（对应实体表的主键） */
    private Long targetId;

    private String extJson;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
