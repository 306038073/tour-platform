package com.tourism.resource.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/** 设置某票种某天某时段的库存（管理端）；已存在则更新。 */
@Data
public class StockSetRequest {
    @NotNull(message = "票种ID不能为空")
    private Long ticketTypeId;
    @NotBlank(message = "日期不能为空")
    private String stockDate;
    private String slot;
    private String slotName;
    @NotNull(message = "总库存不能为空")
    @Min(value = 0, message = "库存不能为负")
    private Integer total;
    private BigDecimal price;
}
