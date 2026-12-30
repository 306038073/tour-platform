package com.tourism.resource.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 库存预扣/释放结果。 */
@Data
@AllArgsConstructor
public class StockLockResult {
    private boolean success;
    private String message;
    /** 预扣后的剩余库存（仅预扣成功时有意义） */
    private Integer remaining;
}
