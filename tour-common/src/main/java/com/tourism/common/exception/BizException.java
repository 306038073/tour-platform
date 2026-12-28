package com.tourism.common.exception;

/**
 * 业务异常：用于“参数对但业务规则不允许”的场景，如库存不足、订单状态不可取消。
 * 全局异常处理器会把它转成统一响应 R.fail(code, message)。
 */
public class BizException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int code;

    public BizException(String message) {
        this(40000, message);
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
