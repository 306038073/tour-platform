package com.tourism.common.exception;

import com.tourism.common.result.R;
import com.tourism.common.result.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 全局异常处理器：统一把异常转成 {code,message,data} 响应，避免各服务写重复的 try/catch。
 * 引入 tour-common 的 MVC 服务自动生效（网关是 WebFlux，不加载）。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 业务异常：code 用异常自带的业务码（如 41001 库存不足） */
    @ExceptionHandler(BizException.class)
    public R<Void> handleBiz(BizException e) {
        return R.fail(e.getCode(), e.getMessage());
    }

    /** 参数校验失败（@Valid 的 @NotBlank/@Size 等） */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.OK)
    public R<Void> handleValid(MethodArgumentNotValidException e) {
        return R.fail(ResultCode.BAD_REQUEST, firstFieldMessage(e.getBindingResult().getFieldError()));
    }

    @ExceptionHandler(BindException.class)
    public R<Void> handleBind(BindException e) {
        return R.fail(ResultCode.BAD_REQUEST, firstFieldMessage(e.getBindingResult().getFieldError()));
    }

    /** 缺少必填参数 / 参数类型不对 / JSON 格式错：都是 400 参数错误 */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public R<Void> handleMissingParam(MissingServletRequestParameterException e) {
        return R.fail(ResultCode.BAD_REQUEST, "缺少参数: " + e.getParameterName());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public R<Void> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return R.fail(ResultCode.BAD_REQUEST, "参数格式错误: " + e.getName());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public R<Void> handleNotReadable(HttpMessageNotReadableException e) {
        return R.fail(ResultCode.BAD_REQUEST, "请求体格式错误");
    }

    /** 兜底：未知异常记录日志并返回 500，不把堆栈暴露给前端 */
    @ExceptionHandler(Exception.class)
    public R<Void> handleOther(Exception e, HttpServletRequest request) {
        log.error("未处理异常 {} {}", request.getMethod(), request.getRequestURI(), e);
        return R.fail(ResultCode.SERVER_ERROR, "服务器内部错误");
    }

    private static String firstFieldMessage(FieldError fe) {
        if (fe == null) {
            return "参数错误";
        }
        return fe.getField() + " " + fe.getDefaultMessage();
    }
}
