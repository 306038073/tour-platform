package com.tourism.order.service;

import com.tourism.order.entity.TicketCode;

import java.util.List;
import java.util.Map;

/** 电子票核销服务。 */
public interface VerifyService {

    /** 核销一张票码（ADMIN）。已核销 → 业务码 40007；成功则订单若全部票码已核销 → 订单置 VERIFIED */
    Map<String, Object> verify(String code, String operator);

    /** 管理员按订单号/票码号查票码 */
    List<TicketCode> codesOfOrder(String orderNo);

    /** 核销记录（最近 limit 条已核销） */
    List<TicketCode> recentVerified(int limit);
}
