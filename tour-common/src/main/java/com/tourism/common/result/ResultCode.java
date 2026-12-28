package com.tourism.common.result;

/**
 * 常用状态码常量，避免代码里到处写魔法数字。
 */
public final class ResultCode {

    private ResultCode() {
    }

    public static final int SUCCESS = 200;
    public static final int BAD_REQUEST = 400;
    public static final int UNAUTHORIZED = 401;
    public static final int FORBIDDEN = 403;
    public static final int NOT_FOUND = 404;
    public static final int SERVER_ERROR = 500;

    /** 业务错误：通用 */
    public static final int BIZ_ERROR = 40000;
    /** 业务错误：订单 */
    public static final int ORDER_ERROR = 41000;
    /** 业务错误：库存 */
    public static final int STOCK_ERROR = 42000;
    /** 业务错误：AI 网关 */
    public static final int AI_ERROR = 43000;
}
