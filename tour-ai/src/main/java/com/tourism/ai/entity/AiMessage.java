package com.tourism.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** AI 消息（t_ai_message）。 */
@Data
@TableName("t_ai_message")
public class AiMessage {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long conversationId;
    private String role;
    private String content;
    private String planJson;
    private String model;
    private Integer latencyMs;
    private Integer cached;
    private LocalDateTime createTime;
    private Integer deleted;
}
