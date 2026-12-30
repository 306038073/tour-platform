package com.tourism.marketing.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 活动位保存请求。 */
@Data
public class BannerSaveRequest {
    private Long id;
    @NotBlank(message = "标题不能为空")
    private String title;
    private String subtitle;
    private String imageUrl;
    private String linkUrl;
    private String position;
    private Integer sort;
    private String startTime;
    private String endTime;
    private Integer status;
}
