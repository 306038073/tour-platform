package com.tourism.lodging.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

/** 房态预扣结果：成功时返回入住几晚 + 总价（按日历价或房型默认价累计）。 */
@Data
@AllArgsConstructor
public class RoomPreDeductResult {
    private boolean success;
    private String message;
    /** 入住晚数 */
    private int nights;
    /** 总价（元） */
    private BigDecimal totalPrice;
    /** 明细：[日期, 单价, 该日剩余] 的字符串，前端展示用 */
    private java.util.List<String> detail;
}
