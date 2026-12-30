package com.tourism.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/** 下单请求。 */
@Data
public class CreateOrderRequest {
    @NotBlank(message = "订单类型不能为空")
    private String orderType; // TICKET / HOTEL / FOOD / ROUTE

    @NotEmpty(message = "订单项不能为空")
    @Valid
    private List<CreateOrderItemRequest> items;

    /** 可选：使用的用户优惠券 id */
    private Long couponId;

    private String remark;
    private String contactName;
    private String contactPhone;

    /** 内部使用：营销价覆盖（秒杀/拼团价），为空则按票种原价。只允许内部接口传。 */
    private java.math.BigDecimal priceOverride;
}
