package com.tourism.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 点赞记录（t_content_like）。 */
@Data
@TableName("t_content_like")
public class ContentLike {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String targetType;
    private Long targetId;
    private Long userId;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;
}
