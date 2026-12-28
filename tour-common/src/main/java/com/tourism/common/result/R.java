package com.tourism.common.result;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.io.Serializable;

/**
 * 统一响应结构：所有服务的接口都返回它，前端只需按 code/message/data 判断。
 *
 * <p>约定：
 * <ul>
 *   <li>code = 200 表示成功</li>
 *   <li>code = 400 参数错误，401 未登录，403 无权限，404 资源不存在，500 服务器内部错误</li>
 *   <li>业务错误用 40000+ 或按模块分配（如 41000 订单相关）</li>
 * </ul>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class R<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private int code;
    private String message;
    private T data;

    public R() {
    }

    public R(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> R<T> ok() {
        return new R<>(200, "success", null);
    }

    public static <T> R<T> ok(T data) {
        return new R<>(200, "success", data);
    }

    public static <T> R<T> fail(int code, String message) {
        return new R<>(code, message, null);
    }

    public static <T> R<T> fail(String message) {
        return new R<>(500, message, null);
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    @Override
    public String toString() {
        return "R{code=" + code + ", message='" + message + "', data=" + data + '}';
    }
}
