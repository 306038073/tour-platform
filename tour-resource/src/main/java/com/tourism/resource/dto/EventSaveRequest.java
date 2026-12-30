package com.tourism.resource.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 新增/修改景点活动请求（管理端）。 */
@Data
public class EventSaveRequest {
    @NotNull(message = "所属景区不能为空")
    private Long scenicId;
    private Long spotId;
    @NotBlank(message = "活动标题不能为空")
    private String title;
    private String type;
    @NotNull(message = "开始时间不能为空")
    private String startTime;
    @NotNull(message = "结束时间不能为空")
    private String endTime;
    private String location;
    private String priceInfo;
    private String coverUrl;
    private String description;
    private Integer status;
}
