package com.tourism.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 新建/修改优惠券模板。 */
@Data
public class CouponSaveRequest {
    private Long id;
    @NotBlank(message = "券名称不能为空")
    private String name;
    /** FULL_REDUCE / DISCOUNT / CASH */
    private String type;
    @NotNull(message = "面额不能为空")
    private BigDecimal faceValue;
    private BigDecimal threshold;
    private BigDecimal discount;
    @NotNull(message = "发行总量不能为空")
    private Integer totalCount;
    private Integer validDays;
    private Integer status;
}
