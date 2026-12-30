package com.tourism.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.order.entity.Order;
import com.tourism.order.entity.TicketCode;
import com.tourism.order.enums.ErrorCodes;
import com.tourism.order.enums.OrderStatus;
import com.tourism.order.enums.TicketCodeStatus;
import com.tourism.order.mapper.OrderMapper;
import com.tourism.order.mapper.TicketCodeMapper;
import com.tourism.order.service.VerifyService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 核销实现。 */
@Service
public class VerifyServiceImpl implements VerifyService {

    private final TicketCodeMapper ticketCodeMapper;
    private final OrderMapper orderMapper;

    public VerifyServiceImpl(TicketCodeMapper ticketCodeMapper, OrderMapper orderMapper) {
        this.ticketCodeMapper = ticketCodeMapper;
        this.orderMapper = orderMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> verify(String codeInput, String operator) {
        String code = codeInput == null ? "" : codeInput.trim().toUpperCase();
        TicketCode tc = ticketCodeMapper.selectOne(new LambdaQueryWrapper<TicketCode>()
                .eq(TicketCode::getCode, code).last("LIMIT 1"));
        if (tc == null) {
            throw new BizException(ErrorCodes.CODE_NOT_FOUND, "票码不存在");
        }
        // 订单必须处于已支付状态（已退款/未支付/已取消的票码不可核销）
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, tc.getOrderNo()).last("LIMIT 1"));
        if (order == null) {
            throw new BizException(ErrorCodes.ORDER_NOT_FOUND, "订单不存在");
        }
        if (order.getStatus() == OrderStatus.REFUNDED.code() || order.getStatus() == OrderStatus.CANCELLED.code() || order.getStatus() == OrderStatus.PENDING.code()) {
            throw new BizException(ErrorCodes.ORDER_STATUS_INVALID, "订单当前状态（" + OrderStatus.labelOf(order.getStatus()) + "）不可核销");
        }
        // 原子置已核销：只有 UNUSED 才能改成功，防止同一码被两个窗口同时核销
        int rows = ticketCodeMapper.update(null, new LambdaUpdateWrapper<TicketCode>()
                .eq(TicketCode::getId, tc.getId())
                .eq(TicketCode::getStatus, TicketCodeStatus.UNUSED.code())
                .set(TicketCode::getStatus, TicketCodeStatus.USED.code())
                .set(TicketCode::getVerifyTime, LocalDateTime.now())
                .set(TicketCode::getVerifyBy, operator));
        if (rows == 0) {
            throw new BizException(ErrorCodes.CODE_ALREADY_USED, "该票码已核销（" + (tc.getVerifyTime() == null ? "" : tc.getVerifyTime()) + "）");
        }
        // 如果订单下所有票码都已核销，则订单状态 PAID → VERIFIED
        Long unused = ticketCodeMapper.selectCount(new LambdaQueryWrapper<TicketCode>()
                .eq(TicketCode::getOrderNo, tc.getOrderNo())
                .eq(TicketCode::getStatus, TicketCodeStatus.UNUSED.code())
                .last("LIMIT 1"));
        if (unused == null || unused == 0) {
            orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                    .eq(Order::getId, order.getId())
                    .eq(Order::getStatus, OrderStatus.PAID.code())
                    .set(Order::getStatus, OrderStatus.VERIFIED.code()));
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("code", tc.getCode());
        res.put("orderNo", tc.getOrderNo());
        res.put("ticketName", tc.getTicketName());
        res.put("useDate", tc.getUseDate());
        res.put("verifyTime", LocalDateTime.now());
        res.put("verifyBy", operator);
        res.put("orderStatus", OrderStatus.labelOf(orderMapper.selectById(order.getId()).getStatus()));
        return res;
    }

    @Override
    public List<TicketCode> codesOfOrder(String orderNo) {
        List<TicketCode> list = ticketCodeMapper.selectList(new LambdaQueryWrapper<TicketCode>().eq(TicketCode::getOrderNo, orderNo));
        for (TicketCode c : list) {
            c.setStatusLabel(c.getStatus() == 1 ? "已核销" : c.getStatus() == 2 ? "已作废" : "未核销");
        }
        return list;
    }

    @Override
    public List<TicketCode> recentVerified(int limit) {
        int n = Math.min(200, Math.max(1, limit));
        List<TicketCode> list = ticketCodeMapper.selectList(new LambdaQueryWrapper<TicketCode>()
                .eq(TicketCode::getStatus, TicketCodeStatus.USED.code())
                .orderByDesc(TicketCode::getVerifyTime)
                .last("LIMIT " + n));
        for (TicketCode c : list) {
            c.setStatusLabel("已核销");
        }
        return list;
    }
}
