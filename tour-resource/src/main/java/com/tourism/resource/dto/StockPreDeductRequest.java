package com.tourism.resource.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 库存预扣请求（M3 下单前调用；orderNo 用于幂等与释放）。 */
@Data
public class StockPreDeductRequest {
    @NotNull(message = "票种ID不能为空")
    private Long ticketTypeId;
    @NotBlank(message = "游玩日期不能为空")
    private String stockDate;
    private String slot;
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少为 1")
    private Integer quantity;
    /** 订单号（幂等键，同一 orderNo 只扣一次） */
    @NotBlank(message = "orderNo 不能为空")
    private String orderNo;
}
