package com.tourism.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 内容审核流水（t_content_audit）。 */
@Data
@TableName("t_content_audit")
public class ContentAudit {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String targetType;
    private Long targetId;
    private String action;
    private String reason;
    private String auditor;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;
}
