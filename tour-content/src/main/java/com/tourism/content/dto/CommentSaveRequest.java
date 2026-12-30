package com.tourism.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 发布评论。 */
@Data
public class CommentSaveRequest {
    @NotBlank(message = "评论对象类型不能为空")
    private String targetType;
    @NotNull(message = "评论对象不能为空")
    private Long targetId;
    private Long parentId;
    @NotBlank(message = "评论内容不能为空")
    @Size(max = 500, message = "评论最长 500 字")
    private String content;
}
