package com.tourism.order.enums;

/** 电子票码状态：0 未核销 1 已核销 2 已作废 */
public enum TicketCodeStatus {
    UNUSED(0, "未核销"),
    USED(1, "已核销"),
    VOID(2, "已作废");

    private final int code;
    private final String label;

    TicketCodeStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int code() {
        return code;
    }

    public String label() {
        return label;
    }
}
