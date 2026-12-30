package com.tourism.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 提交投诉。 */
@Data
public class ComplaintSaveRequest {
    private String orderNo;
    private Long scenicId;
    private String category;
    @NotBlank(message = "投诉标题不能为空")
    @Size(max = 128, message = "标题最长 128 字")
    private String title;
    @NotBlank(message = "投诉内容不能为空")
    @Size(max = 2000, message = "内容最长 2000 字")
    private String content;
    private String images;
    private String contact;
}
