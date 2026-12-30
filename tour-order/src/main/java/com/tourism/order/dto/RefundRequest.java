package com.tourism.order.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 申请退款 / 审核退款请求。 */
@Data
public class RefundRequest {
    @NotBlank(message = "订单号不能为空")
    private String orderNo;
    /** 申请退款原因（用户） */
    private String reason;
    /** 审核备注（管理员） */
    private String auditRemark;
}
