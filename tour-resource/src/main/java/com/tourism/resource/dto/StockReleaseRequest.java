package com.tourism.resource.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 释放预扣请求（超时未支付回滚 / 取消订单）。 */
@Data
public class StockReleaseRequest {
    @NotNull(message = "票种ID不能为空")
    private Long ticketTypeId;
    @NotBlank(message = "游玩日期不能为空")
    private String stockDate;
    private String slot;
    @NotNull(message = "数量不能为空")
    private Integer quantity;
    @NotBlank(message = "orderNo 不能为空")
    private String orderNo;
}
