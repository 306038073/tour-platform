package com.tourism.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 下单的一个项目（一行）。 */
@Data
public class CreateOrderItemRequest {
    /** 票种 ID（TICKET）或房型 ID（HOTEL）；FOOD 用 bizId 作为美食套餐 id */
    @NotNull(message = "商品ID不能为空")
    private Long bizId;

    /** 使用日期 yyyy-MM-dd（门票游玩日期；住宿入住日期） */
    private String useDate;

    /** 结束日期 yyyy-MM-dd（住宿离店日期；其他类型忽略） */
    private String endDate;

    /** 时段编码（如 MORNING/AFTERNOON/ALL；门票默认 ALL） */
    private String slot;

    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少为 1")
    private Integer quantity;
}
