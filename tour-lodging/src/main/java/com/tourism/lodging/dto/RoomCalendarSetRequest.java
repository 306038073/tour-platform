package com.tourism.lodging.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 设置房态日历请求（管理端）：可传 开始日期~结束日期 批量设置，
 * total/price 为空表示不改该项（只调价或只改库存）。
 */
@Data
public class RoomCalendarSetRequest {
    @NotNull(message = "房型ID不能为空")
    private Long roomTypeId;
    @NotBlank(message = "开始日期不能为空")
    private String startDate;
    /** 结束日期（含）；为空则只设置开始当天 */
    private String endDate;
    @Min(value = 0, message = "库存不能为负")
    private Integer total;
    @Min(value = 0, message = "价格不能为负")
    private BigDecimal price;
    private String remark;
}
