package com.tourism.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** AI 调用指标（t_ai_invoke_log）：语义缓存 / 级联路由 / 评测 出数用。 */
@Data
@TableName("t_ai_invoke_log")
public class AiInvokeLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String scene;
    private String routeMode;
    private String model;
    private String promptKey;
    private Integer cacheHit;
    private Integer fallback;
    private Integer latencyMs;
    private Integer success;
    private String errorMsg;
    private LocalDateTime createTime;
}
