package com.tourism.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tourism.common.exception.BizException;
import com.tourism.order.entity.Order;
import com.tourism.order.entity.OrderItem;
import com.tourism.order.entity.PaymentFlow;
import com.tourism.order.entity.Refund;
import com.tourism.order.entity.TicketCode;
import com.tourism.order.enums.ErrorCodes;
import com.tourism.order.enums.OrderStatus;
import com.tourism.order.enums.RefundStatus;
import com.tourism.order.enums.TicketCodeStatus;
import com.tourism.order.feign.LodgingClient;
import com.tourism.order.feign.ResourceClient;
import com.tourism.order.mapper.OrderItemMapper;
import com.tourism.order.mapper.OrderMapper;
import com.tourism.order.mapper.PaymentFlowMapper;
import com.tourism.order.mapper.RefundMapper;
import com.tourism.order.mapper.TicketCodeMapper;
import com.tourism.order.service.RefundService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** 退款实现（模拟原路退回，不接真实支付渠道）。 */
@Service
public class RefundServiceImpl implements RefundService {

    private static final Logger log = LoggerFactory.getLogger(RefundServiceImpl.class);

    private final RefundMapper refundMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper itemMapper;
    private final TicketCodeMapper ticketCodeMapper;
    private final PaymentFlowMapper paymentFlowMapper;
    private final ResourceClient resourceClient;
    private final LodgingClient lodgingClient;

    public RefundServiceImpl(RefundMapper refundMapper, OrderMapper orderMapper, OrderItemMapper itemMapper,
                             TicketCodeMapper ticketCodeMapper, PaymentFlowMapper paymentFlowMapper,
                             ResourceClient resourceClient, LodgingClient lodgingClient) {
        this.refundMapper = refundMapper;
        this.orderMapper = orderMapper;
        this.itemMapper = itemMapper;
        this.ticketCodeMapper = ticketCodeMapper;
        this.paymentFlowMapper = paymentFlowMapper;
        this.resourceClient = resourceClient;
        this.lodgingClient = lodgingClient;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Refund apply(Long userId, String orderNo, String reason) {
        Order order = findOrder(orderNo);
        if (!order.getUserId().equals(userId)) {
            throw new BizException(ErrorCodes.ORDER_FORBIDDEN, "不能退他人的订单");
        }
        if (order.getStatus() != OrderStatus.PAID.code() && order.getStatus() != OrderStatus.VERIFIED.code()) {
            throw new BizException(ErrorCodes.REFUND_NOT_ALLOWED,
                    "订单当前状态（" + OrderStatus.labelOf(order.getStatus()) + "）不可申请退款");
        }
        Long pending = refundMapper.selectCount(new LambdaQueryWrapper<Refund>()
                .eq(Refund::getOrderNo, orderNo).eq(Refund::getStatus, RefundStatus.PENDING.code()));
        if (pending != null && pending > 0) {
            throw new BizException(ErrorCodes.REFUND_NOT_ALLOWED, "该订单已有待处理的退款申请");
        }
        // 已核销过的票码不允许退款（避免“用了再退”）
        Long used = ticketCodeMapper.selectCount(new LambdaQueryWrapper<TicketCode>()
                .eq(TicketCode::getOrderNo, orderNo).eq(TicketCode::getStatus, TicketCodeStatus.USED.code()));
        if (used != null && used > 0) {
            throw new BizException(ErrorCodes.REFUND_NOT_ALLOWED, "门票已核销，不支持退款");
        }
        Refund r = new Refund();
        r.setRefundNo("RF" + System.currentTimeMillis() + (100 + ThreadLocalRandom.current().nextInt(900)));
        r.setOrderNo(orderNo);
        r.setUserId(userId);
        r.setAmount(order.getPayAmount());
        r.setReason(reason);
        r.setStatus(RefundStatus.PENDING.code());
        refundMapper.insert(r);
        return label(refundMapper.selectById(r.getId()));
    }

    @Override
    public List<Refund> myRefunds(Long userId) {
        return refundMapper.selectList(new LambdaQueryWrapper<Refund>()
                .eq(Refund::getUserId, userId).orderByDesc(Refund::getId)).stream().map(this::label).toList();
    }

    @Override
    public List<Refund> adminList(Integer status) {
        return refundMapper.selectList(new LambdaQueryWrapper<Refund>()
                .eq(status != null, Refund::getStatus, status).orderByDesc(Refund::getId)).stream().map(this::label).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Refund approve(String refundNo, String operator, String auditRemark) {
        Refund r = mustFind(refundNo);
        if (r.getStatus() != RefundStatus.PENDING.code()) {
            throw new BizException(ErrorCodes.ORDER_STATUS_INVALID, "该退款申请已处理过");
        }
        Order order = findOrder(r.getOrderNo());
        if (!OrderStatus.of(order.getStatus()).canGoTo(OrderStatus.REFUNDED)) {
            throw new BizException(ErrorCodes.ORDER_STATUS_INVALID,
                    "订单当前状态（" + OrderStatus.labelOf(order.getStatus()) + "）不可退款");
        }
        int rows = refundMapper.update(null, new LambdaUpdateWrapper<Refund>()
                .eq(Refund::getId, r.getId()).eq(Refund::getStatus, RefundStatus.PENDING.code())
                .set(Refund::getStatus, RefundStatus.REFUNDED.code())
                .set(Refund::getAuditBy, operator).set(Refund::getAuditTime, LocalDateTime.now())
                .set(Refund::getAuditRemark, auditRemark));
        if (rows == 0) {
            throw new BizException(ErrorCodes.ORDER_STATUS_INVALID, "该退款申请已处理过");
        }
        orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, order.getStatus())
                .set(Order::getStatus, OrderStatus.REFUNDED.code())
                .set(Order::getPayStatus, 2));
        // 支付流水标记已退款
        paymentFlowMapper.update(null, new LambdaUpdateWrapper<PaymentFlow>()
                .eq(PaymentFlow::getOrderNo, order.getOrderNo()).set(PaymentFlow::getStatus, 2));
        // 票码作废 + 释放库存
        List<OrderItem> items = itemMapper.selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderNo, order.getOrderNo()));
        if (!items.isEmpty() && "TICKET".equals(items.get(0).getItemType())) {
            ticketCodeMapper.update(null, new LambdaUpdateWrapper<TicketCode>()
                    .eq(TicketCode::getOrderNo, order.getOrderNo())
                    .eq(TicketCode::getStatus, TicketCodeStatus.UNUSED.code())
                    .set(TicketCode::getStatus, TicketCodeStatus.VOID.code()));
            for (OrderItem it : items) {
                try {
                    Map<String, Object> body = new HashMap<>();
                    body.put("ticketTypeId", it.getBizId());
                    body.put("stockDate", it.getUseDate().toString());
                    body.put("slot", it.getSlot());
                    body.put("quantity", it.getQuantity());
                    body.put("orderNo", order.getOrderNo());
                    resourceClient.release(body);
                } catch (Exception e) {
                    log.error("退款释放门票库存失败 orderNo={}: {}", order.getOrderNo(), e.getMessage());
                }
            }
        } else {
            for (OrderItem it : items) {
                try {
                    Map<String, Object> body = new HashMap<>();
                    body.put("roomTypeId", it.getBizId());
                    body.put("checkIn", it.getUseDate().toString());
                    body.put("checkOut", it.getEndDate().toString());
                    body.put("rooms", it.getQuantity());
                    body.put("orderNo", order.getOrderNo());
                    lodgingClient.release(body);
                } catch (Exception e) {
                    log.error("退款释放房态失败 orderNo={}: {}", order.getOrderNo(), e.getMessage());
                }
            }
        }
        return label(refundMapper.selectById(r.getId()));
    }

    @Override
    public Refund reject(String refundNo, String operator, String auditRemark) {
        Refund r = mustFind(refundNo);
        if (r.getStatus() != RefundStatus.PENDING.code()) {
            throw new BizException(ErrorCodes.ORDER_STATUS_INVALID, "该退款申请已处理过");
        }
        refundMapper.update(null, new LambdaUpdateWrapper<Refund>()
                .eq(Refund::getId, r.getId()).eq(Refund::getStatus, RefundStatus.PENDING.code())
                .set(Refund::getStatus, RefundStatus.REJECTED.code())
                .set(Refund::getAuditBy, operator).set(Refund::getAuditTime, LocalDateTime.now())
                .set(Refund::getAuditRemark, auditRemark));
        return label(refundMapper.selectById(r.getId()));
    }

    @Override
    public Map<String, Object> stats() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("pending", refundMapper.selectCount(new LambdaQueryWrapper<Refund>().eq(Refund::getStatus, RefundStatus.PENDING.code())));
        res.put("refunded", refundMapper.selectCount(new LambdaQueryWrapper<Refund>().eq(Refund::getStatus, RefundStatus.REFUNDED.code())));
        res.put("rejected", refundMapper.selectCount(new LambdaQueryWrapper<Refund>().eq(Refund::getStatus, RefundStatus.REJECTED.code())));
        return res;
    }

    private Refund mustFind(String refundNo) {
        Refund r = refundMapper.selectOne(new LambdaQueryWrapper<Refund>().eq(Refund::getRefundNo, refundNo).last("LIMIT 1"));
        if (r == null) throw new BizException(ErrorCodes.REFUND_NOT_FOUND, "退款申请不存在: " + refundNo);
        return r;
    }

    private Order findOrder(String orderNo) {
        Order o = orderMapper.selectOne(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo).last("LIMIT 1"));
        if (o == null) throw new BizException(ErrorCodes.ORDER_NOT_FOUND, "订单不存在: " + orderNo);
        return o;
    }

    private Refund label(Refund r) {
        if (r == null) return null;
        r.setStatusLabel(r.getStatus() == 1 ? "已退款" : r.getStatus() == 2 ? "已拒绝" : "待处理");
        return r;
    }
}
