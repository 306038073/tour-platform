package com.tourism.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 语义缓存落库记录（t_ai_semantic_cache），供评测回放。 */
@Data
@TableName("t_ai_semantic_cache")
public class AiSemanticCache {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String scene;
    private String intent;
    private String intentHash;
    private String resultJson;
    private Integer hitCount;
    private LocalDateTime expireAt;
    private LocalDateTime createTime;
}
