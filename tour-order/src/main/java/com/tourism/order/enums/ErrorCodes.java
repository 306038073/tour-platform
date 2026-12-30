package com.tourism.order.enums;

/**
 * 订单域业务错误码（4xxxx，详见 docs/接口契约-M3-交易.md）。
 */
public final class ErrorCodes {
    private ErrorCodes() {
    }

    /** 订单不存在 */
    public static final int ORDER_NOT_FOUND = 40001;
    /** 订单状态不允许此操作 */
    public static final int ORDER_STATUS_INVALID = 40002;
    /** 库存不足 */
    public static final int STOCK_INSUFFICIENT = 40003;
    /** 超过限购数量 */
    public static final int QUANTITY_EXCEEDED = 40004;
    /** 业务对象不存在（票种/房型） */
    public static final int BIZ_NOT_FOUND = 40005;
    /** 票码不存在 */
    public static final int CODE_NOT_FOUND = 40006;
    /** 票码已核销 */
    public static final int CODE_ALREADY_USED = 40007;
    /** 优惠券不可用 */
    public static final int COUPON_INVALID = 40008;
    /** 无权操作他人订单 */
    public static final int ORDER_FORBIDDEN = 40009;
    /** 未过支付期/不符合退款条件 */
    public static final int REFUND_NOT_ALLOWED = 40010;
    /** 退款申请不存在 */
    public static final int REFUND_NOT_FOUND = 40011;
    /** 排队号不存在 */
    public static final int QUEUE_NOT_FOUND = 40012;
    /** 订单项为空 */
    public static final int ITEMS_EMPTY = 40013;
    /** 服务内部调用失败（依赖服务不可用） */
    public static final int DEPENDENCY_FAILED = 40014;
}
