package com.tourism.content.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 回复投诉。 */
@Data
public class ReplyRequest {
    @NotBlank(message = "回复内容不能为空")
    private String reply;
    /** 0 处理中 2 已回复/已解决 3 关闭 */
    private Integer status;
}
