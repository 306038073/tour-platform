package com.tourism.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 发布/修改游记攻略。 */
@Data
public class NoteSaveRequest {
    private Long id;
    /** NOTE 游记 / GUIDE 攻略 */
    private String type;
    @NotBlank(message = "标题不能为空")
    @Size(max = 128, message = "标题最长 128 字")
    private String title;
    private String coverUrl;
    @Size(max = 255, message = "摘要最长 255 字")
    private String summary;
    @NotBlank(message = "正文不能为空")
    private String content;
    /** 逗号分隔图片 URL 或 JSON 数组字符串 */
    private String images;
    private Long scenicId;
    private Long spotId;
    private String tags;
    private Integer days;
}
