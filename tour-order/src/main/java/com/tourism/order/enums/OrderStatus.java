package com.tourism.order.enums;

import java.util.Map;
import java.util.Set;

/**
 * 订单状态机（ADR-005：统一枚举 + 合法迁移表，禁止散落 if-else）。
 *
 * <pre>
 *   PENDING ──pay──▶ PAID ──verify──▶ VERIFIED
 *      │                │
 *      ├──cancel/timeout──▶ CANCELLED
 *      └──(无)           └──refund──▶ REFUNDED
 * </pre>
 */
public enum OrderStatus {
    PENDING(0, "待支付"),
    PAID(1, "已支付"),
    VERIFIED(2, "已核销"),
    REFUNDED(3, "已退款"),
    CANCELLED(4, "已取消");

    private final int code;
    private final String label;

    OrderStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int code() {
        return code;
    }

    public String label() {
        return label;
    }

    /** 合法迁移表：当前状态 → 允许迁移到的状态集合 */
    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = Map.of(
            PENDING, Set.of(PAID, CANCELLED),
            PAID, Set.of(VERIFIED, REFUNDED),
            VERIFIED, Set.of(REFUNDED),
            REFUNDED, Set.of(),
            CANCELLED, Set.of()
    );

    public boolean canGoTo(OrderStatus target) {
        return TRANSITIONS.getOrDefault(this, Set.of()).contains(target);
    }

    public static OrderStatus of(Integer code) {
        if (code == null) return null;
        for (OrderStatus s : values()) if (s.code == code) return s;
        return null;
    }

    public static String labelOf(Integer code) {
        OrderStatus s = of(code);
        return s == null ? "未知" : s.label;
    }
}
