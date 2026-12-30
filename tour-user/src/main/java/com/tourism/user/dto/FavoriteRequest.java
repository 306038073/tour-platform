package com.tourism.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 收藏/取消收藏请求。 */
@Data
public class FavoriteRequest {

    /** 收藏类型：spot / guide / note / homestay / pack */
    @NotBlank(message = "收藏类型不能为空")
    @Size(max = 30)
    private String targetType;

    @NotNull(message = "目标ID不能为空")
    private Long targetId;
}
