package com.tourism.marketing.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 拼团活动保存请求。 */
@Data
public class GroupbuySaveRequest {
    private Long id;
    @NotBlank(message = "拼团名称不能为空")
    private String name;
    @NotNull(message = "票种ID不能为空")
    private Long ticketTypeId;
    @NotNull(message = "拼团价不能为空")
    private BigDecimal groupPrice;
    @Min(value = 2, message = "成团人数至少 2")
    private Integer groupSize;
    private Integer validMinutes;
    private Integer totalStock;
    @NotBlank(message = "开始时间不能为空")
    private String startTime;
    @NotBlank(message = "结束时间不能为空")
    private String endTime;
    private Integer status;
}
