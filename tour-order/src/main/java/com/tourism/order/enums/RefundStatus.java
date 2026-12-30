package com.tourism.order.enums;

/** 退款状态：0 待处理 1 已退款 2 已拒绝 */
public enum RefundStatus {
    PENDING(0, "待处理"),
    REFUNDED(1, "已退款"),
    REJECTED(2, "已拒绝");

    private final int code;
    private final String label;

    RefundStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int code() { return code; }
    public String label() { return label; }
}
