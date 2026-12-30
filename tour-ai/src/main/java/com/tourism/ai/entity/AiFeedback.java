package com.tourism.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** AI 结果反馈（t_ai_feedback）。 */
@Data
@TableName("t_ai_feedback")
public class AiFeedback {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String scene;
    private String refNo;
    private Integer rating;
    private String content;
    private String sentiment;
    private Integer handled;
    private LocalDateTime createTime;
    private Integer deleted;
}
