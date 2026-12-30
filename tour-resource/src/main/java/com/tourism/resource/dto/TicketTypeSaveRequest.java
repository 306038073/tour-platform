package com.tourism.resource.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 新增/修改票种请求（管理端）。 */
@Data
public class TicketTypeSaveRequest {
    @NotNull(message = "所属景区不能为空")
    private Long scenicId;
    @NotBlank(message = "票种名称不能为空")
    private String name;
    @NotNull(message = "票价不能为空")
    @DecimalMin(value = "0", message = "票价不能为负")
    private BigDecimal price;
    private BigDecimal originalPrice;
    @Min(value = 0, message = "库存不能为负")
    private Integer stockDaily;
    private Integer stockMode;
    @Min(value = 1, message = "每单限购至少 1 张")
    private Integer maxPerOrder;
    private Integer validDays;
    private String saleStart;
    private String saleEnd;
    private String refundRule;
    private String useTime;
    private Integer status;
    private Integer sort;
}
