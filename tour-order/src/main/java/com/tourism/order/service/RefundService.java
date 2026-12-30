package com.tourism.order.service;

import com.tourism.order.entity.Refund;

import java.util.List;
import java.util.Map;

/** 退款服务。 */
public interface RefundService {

    /** 用户申请退款（仅已支付/已核销订单；同一订单只能有一个进行中的申请） */
    Refund apply(Long userId, String orderNo, String reason);

    /** 用户查看自己的退款申请 */
    List<Refund> myRefunds(Long userId);

    /** 管理员：退款申请列表（status 可选） */
    List<Refund> adminList(Integer status);

    /** 管理员审核通过：退款到账（模拟） + 释放库存 + 票码作废 + 订单置已退款 */
    Refund approve(String refundNo, String operator, String auditRemark);

    /** 管理员审核拒绝 */
    Refund reject(String refundNo, String operator, String auditRemark);

    Map<String, Object> stats();
}
