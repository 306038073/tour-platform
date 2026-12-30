package com.tourism.marketing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 促销活动保存请求。 */
@Data
public class PromotionSaveRequest {
    private Long id;
    @NotBlank(message = "活动名称不能为空")
    private String name;
    /** FULL_REDUCE / CASH / DISCOUNT */
    private String type;
    private BigDecimal threshold;
    @NotNull(message = "减免金额不能为空")
    private BigDecimal faceValue;
    private BigDecimal discount;
    /** 适用订单类型，逗号分隔 */
    private String orderTypes;
    /** yyyy-MM-dd HH:mm:ss */
    @NotBlank(message = "开始时间不能为空")
    private String startTime;
    @NotBlank(message = "结束时间不能为空")
    private String endTime;
    private Integer status;
}
