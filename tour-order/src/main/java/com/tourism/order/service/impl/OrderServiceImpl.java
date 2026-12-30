package com.tourism.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tourism.common.exception.BizException;
import com.tourism.order.dto.CreateOrderItemRequest;
import com.tourism.order.dto.CreateOrderRequest;
import com.tourism.order.dto.OrderDetailVO;
import com.tourism.order.entity.Order;
import com.tourism.order.entity.OrderItem;
import com.tourism.order.entity.PaymentFlow;
import com.tourism.order.entity.TicketCode;
import com.tourism.order.enums.ErrorCodes;
import com.tourism.order.enums.OrderStatus;
import com.tourism.order.enums.TicketCodeStatus;
import com.tourism.order.feign.LodgingClient;
import com.tourism.order.feign.ResourceClient;
import com.tourism.order.mapper.OrderItemMapper;
import com.tourism.order.mapper.OrderMapper;
import com.tourism.order.mapper.PaymentFlowMapper;
import com.tourism.order.mapper.TicketCodeMapper;
import com.tourism.order.service.CouponService;
import com.tourism.order.service.OrderService;
import com.tourism.common.result.R;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 订单核心实现。
 *
 * <p>关键设计：
 * <ul>
 *   <li><b>防超卖</b>：下单时先调用 resource/lodging 的原子预扣接口；预扣失败直接告诉用户“库存不足”，
 *       只有预扣成功才落订单。取消/超时释放库存。真正的并发安全在预扣 SQL 里（sold + qty &lt;= total）。</li>
 *   <li><b>幂等</b>：支付/取消都先判断状态；重复支付直接返回成功结果；重复取消不报错。</li>
 *   <li><b>状态机</b>：所有状态变更都走 OrderStatus.canGoTo 校验，避免非法流转。</li>
 *   <li><b>票码</b>：门票支付成功后生成 N 张电子票码（每人一张），核销时一次性用掉。</li>
 * </ul>
 */
@Service
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final OrderMapper orderMapper;
    private final OrderItemMapper itemMapper;
    private final PaymentFlowMapper paymentFlowMapper;
    private final TicketCodeMapper ticketCodeMapper;
    private final ResourceClient resourceClient;
    private final LodgingClient lodgingClient;
    private final CouponService couponService;
    private final ObjectMapper objectMapper;

    /** 内部下单时的营销价覆盖（ThreadLocal，外部接口永远为 null） */
    private static final ThreadLocal<BigDecimal> PRICE_OVERRIDE = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> INTERNAL_CALL = new ThreadLocal<>();

    @Value("${order.items.max-quantity:10}")
    private int maxQuantity;
    @Value("${order.pay-timeout-minutes:30}")
    private int payTimeoutMinutes;

    public OrderServiceImpl(OrderMapper orderMapper, OrderItemMapper itemMapper, PaymentFlowMapper paymentFlowMapper,
                            TicketCodeMapper ticketCodeMapper, ResourceClient resourceClient,
                            LodgingClient lodgingClient, CouponService couponService, ObjectMapper objectMapper) {
        this.orderMapper = orderMapper;
        this.itemMapper = itemMapper;
        this.paymentFlowMapper = paymentFlowMapper;
        this.ticketCodeMapper = ticketCodeMapper;
        this.resourceClient = resourceClient;
        this.lodgingClient = lodgingClient;
        this.couponService = couponService;
        this.objectMapper = objectMapper;
    }

    // ==================== 下单 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDetailVO create(Long userId, CreateOrderRequest req) {
        String orderType = req.getOrderType() == null ? "TICKET" : req.getOrderType().trim().toUpperCase();
        if (!List.of("TICKET", "HOTEL", "FOOD", "ROUTE").contains(orderType)) {
            throw new BizException(400, "不支持的订单类型: " + req.getOrderType());
        }
        if (!"TICKET".equals(orderType) && !"HOTEL".equals(orderType)) {
            throw new BizException(400, "M3 暂只支持门票(TICKET)与住宿(HOTEL)下单，美食/路线套餐后续开放");
        }
        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new BizException(ErrorCodes.ITEMS_EMPTY, "订单项不能为空");
        }

        // 1) 组装订单号；校验数量上限；按每一行解析商品信息
        BigDecimal internalPriceOverride = PRICE_OVERRIDE.get();
        String orderNo = genOrderNo();
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal payAmount;
        List<OrderItem> items = new ArrayList<>();
        List<TicketCode> codes = new ArrayList<>();
        Long scenicId = null;
        String bizName = null;
        Map<String, Object> ext = new LinkedHashMap<>();
        ext.put("orderType", orderType);

        for (CreateOrderItemRequest ir : req.getItems()) {
            int qty = ir.getQuantity() == null ? 0 : ir.getQuantity();
            if (qty < 1 || qty > maxQuantity) {
                throw new BizException(ErrorCodes.QUANTITY_EXCEEDED, "单次最多购买 " + maxQuantity + " 张/间");
            }
            if ("TICKET".equals(orderType)) {
                Map<String, Object> ticket = feignData(resourceClient.ticketDetail(ir.getBizId()), "票种不存在或已下架");
                if (ticket == null) {
                    throw new BizException(ErrorCodes.BIZ_NOT_FOUND, "票种不存在: " + ir.getBizId());
                }
                String statusStr = String.valueOf(ticket.get("status"));
                if (!"1".equals(statusStr)) {
                    throw new BizException(ErrorCodes.BIZ_NOT_FOUND, "票种未上架: " + ticket.get("name"));
                }
                Integer maxPer = ticket.get("maxPerOrder") == null ? null : Integer.valueOf(String.valueOf(ticket.get("maxPerOrder")));
                if (maxPer != null && maxPer > 0 && qty > maxPer) {
                    throw new BizException(ErrorCodes.QUANTITY_EXCEEDED, "该票种每人限购 " + maxPer + " 张");
                }
                LocalDate useDate = parseDate(ir.getUseDate(), "游玩日期");
                if (useDate == null) {
                    throw new BizException(400, "门票下单必须填写游玩日期 useDate");
                }
                String slot = (ir.getSlot() == null || ir.getSlot().isBlank()) ? "ALL" : ir.getSlot().trim();
                BigDecimal unitPrice = decimalOf(ticket.get("price"));
                if (unitPrice == null) {
                    throw new BizException(ErrorCodes.BIZ_NOT_FOUND, "票种价格异常");
                }
                // 内部营销价（秒杀/拼团）：只允许通过 internalCreateAndPay 传入（外部 Controller 不接受该字段）
                if (internalPriceOverride != null && internalPriceOverride.compareTo(BigDecimal.ZERO) >= 0) {
                    unitPrice = internalPriceOverride;
                }
                // 预扣库存（原子、幂等）
                Map<String, Object> lockReq = new HashMap<>();
                lockReq.put("ticketTypeId", ir.getBizId());
                lockReq.put("stockDate", useDate.toString());
                lockReq.put("slot", slot);
                lockReq.put("quantity", qty);
                lockReq.put("orderNo", orderNo);
                Map<String, Object> lock = feignData(resourceClient.preDeduct(lockReq), "库存服务暂不可用，请稍后再试");
                if (lock == null || !Boolean.TRUE.equals(lock.get("success"))) {
                    String msg = lock == null ? "库存不足" : String.valueOf(lock.get("message"));
                    throw new BizException(ErrorCodes.STOCK_INSUFFICIENT, msg);
                }
                BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(qty));
                totalAmount = totalAmount.add(subtotal);
                scenicId = ticket.get("scenicId") == null ? scenicId : Long.valueOf(String.valueOf(ticket.get("scenicId")));
                bizName = String.valueOf(ticket.get("name"));

                OrderItem item = new OrderItem();
                item.setOrderNo(orderNo);
                item.setItemType("TICKET");
                item.setBizId(ir.getBizId());
                item.setBizName(bizName);
                item.setUseDate(useDate);
                item.setSlot(slot);
                item.setSlotName(slotName(slot));
                item.setQuantity(qty);
                item.setUnitPrice(unitPrice);
                item.setSubtotal(subtotal);
                items.add(item);

                // 每张票生成一个核销码：T-<orderNo后6位>-<序号>
                String suffix = orderNo.substring(orderNo.length() - 6);
                for (int i = 0; i < qty; i++) {
                    TicketCode c = new TicketCode();
                    c.setCode("T-" + suffix + "-" + (i + 1));
                    c.setOrderNo(orderNo);
                    c.setTicketTypeId(ir.getBizId());
                    c.setTicketName(bizName);
                    c.setUseDate(useDate);
                    c.setSlot(slot);
                    c.setStatus(TicketCodeStatus.UNUSED.code());
                    codes.add(c);
                }
                ext.put("contactPhone", req.getContactPhone());
            } else { // HOTEL
                Map<String, Object> room = feignData(lodgingClient.roomDetail(ir.getBizId()), "房型不存在");
                if (room == null) {
                    throw new BizException(ErrorCodes.BIZ_NOT_FOUND, "房型不存在: " + ir.getBizId());
                }
                if (!"1".equals(String.valueOf(room.get("status")))) {
                    throw new BizException(ErrorCodes.BIZ_NOT_FOUND, "房型未上架: " + room.get("name"));
                }
                LocalDate checkIn = parseDate(ir.getUseDate(), "入住日期");
                LocalDate checkOut = parseDate(ir.getEndDate(), "离店日期");
                if (checkIn == null || checkOut == null) {
                    throw new BizException(400, "住宿下单必须填写入住日期 useDate 与离店日期 endDate");
                }
                if (!checkOut.isAfter(checkIn)) {
                    throw new BizException(400, "离店日期必须晚于入住日期");
                }
                Map<String, Object> lockReq = new HashMap<>();
                lockReq.put("roomTypeId", ir.getBizId());
                lockReq.put("checkIn", checkIn.toString());
                lockReq.put("checkOut", checkOut.toString());
                lockReq.put("rooms", qty);
                lockReq.put("orderNo", orderNo);
                Map<String, Object> lock = feignData(lodgingClient.preDeduct(lockReq), "住宿服务暂不可用，请稍后再试");
                if (lock == null || !Boolean.TRUE.equals(lock.get("success"))) {
                    String msg = lock == null ? "房态不足" : String.valueOf(lock.get("message"));
                    throw new BizException(ErrorCodes.STOCK_INSUFFICIENT, msg);
                }
                BigDecimal subtotal = decimalOf(lock.get("totalPrice"));
                if (subtotal == null) {
                    BigDecimal roomPrice = decimalOf(room.get("basePrice"));
                    long nights = java.time.temporal.ChronoUnit.DAYS.between(checkIn, checkOut);
                    subtotal = roomPrice == null ? BigDecimal.ZERO : roomPrice.multiply(BigDecimal.valueOf(nights)).multiply(BigDecimal.valueOf(qty));
                }
                totalAmount = totalAmount.add(subtotal);
                Long homestayId = room.get("homestayId") == null ? null : Long.valueOf(String.valueOf(room.get("homestayId")));
                scenicId = homestayId == null ? scenicId : homestayId;
                bizName = String.valueOf(room.get("name"));

                OrderItem item = new OrderItem();
                item.setOrderNo(orderNo);
                item.setItemType("HOTEL");
                item.setBizId(ir.getBizId());
                item.setBizName(bizName);
                item.setUseDate(checkIn);
                item.setEndDate(checkOut);
                item.setQuantity(qty);
                item.setUnitPrice(subtotal.divide(BigDecimal.valueOf(Math.max(1, lock.get("nights") == null ? 1 : Integer.parseInt(String.valueOf(lock.get("nights"))))), 2, RoundingMode.HALF_UP));
                item.setSubtotal(subtotal);
                item.setExtJson(toJson(Map.of("nights", lock.get("nights") == null ? 1 : lock.get("nights"))));
                items.add(item);
                ext.put("nights", lock.get("nights"));
            }
        }

        // 2) 优惠券（可选）：校验并计算优惠金额
        BigDecimal discount = BigDecimal.ZERO;
        if (req.getCouponId() != null) {
            discount = couponService.calcDiscount(userId, req.getCouponId(), totalAmount);
        }
        payAmount = totalAmount.subtract(discount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        // 3) 落订单（PENDING）
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setOrderType(orderType);
        order.setBizId(items.get(0).getBizId());
        order.setBizName(bizName);
        order.setScenicId(scenicId);
        order.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        order.setDiscountAmount(discount.setScale(2, RoundingMode.HALF_UP));
        order.setPayAmount(payAmount);
        order.setStatus(OrderStatus.PENDING.code());
        order.setPayStatus(0);
        order.setExpireTime(LocalDateTime.now().plusMinutes(payTimeoutMinutes));
        order.setCouponId(req.getCouponId());
        order.setRemark(req.getRemark());
        order.setContactName(req.getContactName());
        order.setContactPhone(req.getContactPhone());
        order.setExtJson(toJson(ext));
        order.setCreateBy(userId);
        order.setDeleted(0);
        orderMapper.insert(order);

        for (OrderItem it : items) {
            itemMapper.insert(it); // 之后要回填 orderItemId 给票码
        }
        // 回填票码的 orderItemId：门票只取第一个 item
        if (!codes.isEmpty()) {
            Long itemId = items.get(0).getId();
            for (TicketCode c : codes) {
                c.setOrderItemId(itemId);
                ticketCodeMapper.insert(c);
            }
        }
        // 优惠券锁定（标记已使用，取消时返还）
        if (req.getCouponId() != null) {
            couponService.markUsed(userId, req.getCouponId(), orderNo);
        }
        return detail(userId, true, orderNo);
    }

    // ==================== 支付 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDetailVO pay(Long userId, String orderNo, String channel) {
        Order order = mustFind(orderNo);
        if (!order.getUserId().equals(userId)) {
            throw new BizException(ErrorCodes.ORDER_FORBIDDEN, "不能支付他人的订单");
        }
        if (OrderStatus.PAID.code() == order.getStatus() || OrderStatus.VERIFIED.code() == order.getStatus()) {
            return detail(userId, true, orderNo); // 幂等：已支付直接返回
        }
        if (OrderStatus.CANCELLED.code() == order.getStatus()) {
            throw new BizException(ErrorCodes.ORDER_STATUS_INVALID, "订单已取消，无法支付");
        }
        if (OrderStatus.REFUNDED.code() == order.getStatus()) {
            throw new BizException(ErrorCodes.ORDER_STATUS_INVALID, "订单已退款，无法支付");
        }
        if (order.getExpireTime() != null && LocalDateTime.now().isAfter(order.getExpireTime())) {
            throw new BizException(ErrorCodes.ORDER_STATUS_INVALID, "订单已超过支付期限，请重新下单");
        }
        if (!OrderStatus.of(order.getStatus()).canGoTo(OrderStatus.PAID)) {
            throw new BizException(ErrorCodes.ORDER_STATUS_INVALID, "当前订单状态不允许支付");
        }
        // 原子更新：where status = PENDING，避免并发重复支付
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, OrderStatus.PENDING.code())
                .set(Order::getStatus, OrderStatus.PAID.code())
                .set(Order::getPayStatus, 1)
                .set(Order::getPayTime, LocalDateTime.now()));
        if (rows == 0) {
            Order fresh = orderMapper.selectById(order.getId());
            if (fresh != null && (OrderStatus.PAID.code() == fresh.getStatus() || OrderStatus.VERIFIED.code() == fresh.getStatus())) {
                return detail(userId, true, orderNo); // 并发下已被别的请求支付
            }
            throw new BizException(ErrorCodes.ORDER_STATUS_INVALID, "订单状态已变化，支付失败");
        }
        // 支付流水
        PaymentFlow flow = new PaymentFlow();
        flow.setFlowNo("PAY" + System.currentTimeMillis() + (100 + ThreadLocalRandom.current().nextInt(900)));
        flow.setOrderNo(orderNo);
        flow.setUserId(userId);
        flow.setChannel(channel == null || channel.isBlank() ? "MOCK" : channel.trim().toUpperCase());
        flow.setAmount(order.getPayAmount());
        flow.setStatus(1);
        flow.setPayTime(LocalDateTime.now());
        flow.setTransactionId("MOCK-" + flow.getFlowNo());
        paymentFlowMapper.insert(flow);
        return detail(userId, true, orderNo);
    }

    // ==================== 取消 / 超时关闭 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDetailVO cancel(Long userId, String orderNo) {
        Order order = mustFind(orderNo);
        if (!order.getUserId().equals(userId)) {
            throw new BizException(ErrorCodes.ORDER_FORBIDDEN, "不能取消他人的订单");
        }
        return doCancel(order, "用户取消");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDetailVO adminClose(String orderNo) {
        Order order = mustFind(orderNo);
        if (order.getStatus() != OrderStatus.PENDING.code()) {
            throw new BizException(ErrorCodes.ORDER_STATUS_INVALID, "只有待支付订单可以关闭");
        }
        return doCancel(order, "管理员关闭");
    }

    /** 取消核心：状态机校验 + 原子置 CANCELLED + 释放预扣库存 + 返还优惠券。幂等。 */
    private OrderDetailVO doCancel(Order order, String remark) {
        if (OrderStatus.CANCELLED.code() == order.getStatus()) {
            return detail(order.getUserId(), true, order.getOrderNo()); // 幂等
        }
        if (!OrderStatus.of(order.getStatus()).canGoTo(OrderStatus.CANCELLED)) {
            throw new BizException(ErrorCodes.ORDER_STATUS_INVALID,
                    "订单当前状态（" + OrderStatus.labelOf(order.getStatus()) + "）不能取消");
        }
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, OrderStatus.PENDING.code())
                .set(Order::getStatus, OrderStatus.CANCELLED.code())
                .set(Order::getRemark, remark));
        if (rows == 0) {
            return detail(order.getUserId(), true, order.getOrderNo());
        }
        // 释放预扣库存（逐项，失败只记日志不影响取消；库存服务会保持幂等）
        List<OrderItem> items = itemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderNo, order.getOrderNo()));
        for (OrderItem it : items) {
            try {
                if ("TICKET".equals(it.getItemType())) {
                    Map<String, Object> body = new HashMap<>();
                    body.put("ticketTypeId", it.getBizId());
                    body.put("stockDate", it.getUseDate().toString());
                    body.put("slot", it.getSlot());
                    body.put("quantity", it.getQuantity());
                    body.put("orderNo", order.getOrderNo());
                    resourceClient.release(body);
                } else if ("HOTEL".equals(it.getItemType())) {
                    Map<String, Object> body = new HashMap<>();
                    body.put("roomTypeId", it.getBizId());
                    body.put("checkIn", it.getUseDate().toString());
                    body.put("checkOut", it.getEndDate().toString());
                    body.put("rooms", it.getQuantity());
                    body.put("orderNo", order.getOrderNo());
                    lodgingClient.release(body);
                }
            } catch (Exception e) {
                log.error("释放库存失败 orderNo={} item={} : {}", order.getOrderNo(), it.getId(), e.getMessage());
                // 记录到订单 extJson 方便补偿排查
            }
        }
        // 返还优惠券
        if (order.getCouponId() != null) {
            try {
                couponService.release(order.getUserId(), order.getCouponId(), order.getOrderNo());
            } catch (Exception e) {
                log.error("返还优惠券失败 orderNo={}: {}", order.getOrderNo(), e.getMessage());
            }
        }
        return detail(order.getUserId(), true, order.getOrderNo());
    }

    @Override
    public int closeExpired() {
        List<Order> expired = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, OrderStatus.PENDING.code())
                .lt(Order::getExpireTime, LocalDateTime.now())
                .last("LIMIT 50"));
        int n = 0;
        for (Order o : expired) {
            try {
                doCancel(o, "超时未支付自动关闭");
                n++;
            } catch (Exception e) {
                log.warn("关闭超时订单失败 {}: {}", o.getOrderNo(), e.getMessage());
            }
        }
        if (n > 0) log.info("已自动关闭 {} 笔超时未支付订单", n);
        return n;
    }

    // ==================== 查询 ====================

    @Override
    public OrderDetailVO detail(Long userId, boolean admin, String orderNo) {
        Order order = mustFind(orderNo);
        if (!admin && !order.getUserId().equals(userId)) {
            throw new BizException(ErrorCodes.ORDER_FORBIDDEN, "无权查看他人订单");
        }
        return buildDetail(order);
    }

    private OrderDetailVO buildDetail(Order order) {
        OrderDetailVO vo = new OrderDetailVO();
        order.setStatusLabel(OrderStatus.labelOf(order.getStatus()));
        order.setPayStatusLabel(order.getPayStatus() == null ? null : (order.getPayStatus() == 1 ? "已支付" : order.getPayStatus() == 2 ? "已退款" : "待支付"));
        vo.setOrder(order);
        vo.setItems(itemMapper.selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderNo, order.getOrderNo())));
        List<TicketCode> codes = ticketCodeMapper.selectList(new LambdaQueryWrapper<TicketCode>().eq(TicketCode::getOrderNo, order.getOrderNo()));
        for (TicketCode c : codes) {
            c.setStatusLabel(c.getStatus() == 1 ? "已核销" : c.getStatus() == 2 ? "已作废" : "未核销");
        }
        vo.setCodes(codes);
        return vo;
    }

    @Override
    public Map<String, Object> myOrders(Long userId, Integer status, int page, int size) {
        return pageOrders(new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId)
                .eq(status != null, Order::getStatus, status), page, size);
    }

    @Override
    public Map<String, Object> adminOrders(Integer status, String orderType, Long userId, int page, int size) {
        return pageOrders(new LambdaQueryWrapper<Order>()
                .eq(status != null, Order::getStatus, status)
                .eq(orderType != null && !orderType.isBlank(), Order::getOrderType, orderType == null ? null : orderType.trim().toUpperCase())
                .eq(userId != null, Order::getUserId, userId), page, size);
    }

    private Map<String, Object> pageOrders(LambdaQueryWrapper<Order> q, int page, int size) {
        int p = Math.max(1, page);
        int s = Math.min(100, Math.max(1, size));
        long total = orderMapper.selectCount(q);
        q.orderByDesc(Order::getId);
        q.last("LIMIT " + ((p - 1) * s) + "," + s);
        List<Order> list = orderMapper.selectList(q);
        for (Order o : list) {
            o.setStatusLabel(OrderStatus.labelOf(o.getStatus()));
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("page", p);
        res.put("size", s);
        res.put("total", total);
        res.put("records", list);
        return res;
    }

    @Override
    public Map<String, Object> stats() {
        Map<String, Object> res = new LinkedHashMap<>();
        for (OrderStatus st : OrderStatus.values()) {
            res.put(st.name().toLowerCase(), orderMapper.selectCount(new LambdaQueryWrapper<Order>().eq(Order::getStatus, st.code())));
        }
        // 今日已支付金额（含已核销/已退款的历史口径：只统计今天支付且当前不是已退款的）
        LocalDateTime dayStart = LocalDate.now().atStartOfDay();
        List<Order> paidToday = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .ge(Order::getPayTime, dayStart)
                .ne(Order::getStatus, OrderStatus.REFUNDED.code()));
        BigDecimal sum = paidToday.stream().map(o -> o.getPayAmount() == null ? BigDecimal.ZERO : o.getPayAmount()).reduce(BigDecimal.ZERO, BigDecimal::add);
        res.put("todayPaidCount", paidToday.size());
        res.put("todayPaidAmount", sum.setScale(2, RoundingMode.HALF_UP));
        return res;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> internalCreateAndPay(Long userId, CreateOrderRequest req) {
        // 只允许内部调用（Controller /internal 已校验 token）；priceOverride 仅在此生效
        BigDecimal override = req.getPriceOverride();
        PRICE_OVERRIDE.set(override);
        try {
            OrderDetailVO d = create(userId, req);
            OrderDetailVO paid = pay(userId, d.getOrder().getOrderNo(), "MOCK");
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("orderNo", paid.getOrder().getOrderNo());
            res.put("payAmount", paid.getOrder().getPayAmount());
            res.put("status", paid.getOrder().getStatus());
            res.put("statusLabel", paid.getOrder().getStatusLabel());
            res.put("codes", paid.getCodes());
            return res;
        } finally {
            PRICE_OVERRIDE.remove();
        }
    }

    // ==================== 工具 ====================

    private Order mustFind(String orderNo) {
        Order o = orderMapper.selectOne(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo).last("LIMIT 1"));
        if (o == null) {
            throw new BizException(ErrorCodes.ORDER_NOT_FOUND, "订单不存在: " + orderNo);
        }
        return o;
    }

    /** 解析 Feign 返回：网络异常 → 依赖失败；code!=200 → 把对方 message 作为业务错误 */
    private <T> T feignData(R<T> r, String fallbackMsg) {
        if (r == null) {
            throw new BizException(ErrorCodes.DEPENDENCY_FAILED, fallbackMsg);
        }
        if (r.getCode() != 200) {
            throw new BizException(ErrorCodes.DEPENDENCY_FAILED, r.getMessage() == null ? fallbackMsg : r.getMessage());
        }
        return r.getData();
    }

    private static String genOrderNo() {
        // 20261230 + 13 位毫秒时间戳后 9 位 + 4 位随机，共 22 位
        String d = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long ts = System.currentTimeMillis() % 1000000000L;
        return d + String.format("%09d", ts) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    private static LocalDate parseDate(String s, String label) {
        if (s == null || s.isBlank()) return null;
        try {
            return LocalDate.parse(s.trim());
        } catch (Exception e) {
            throw new BizException(400, label + "格式应为 yyyy-MM-dd");
        }
    }

    private static String slotName(String slot) {
        return switch (slot) {
            case "ALL" -> "全天";
            case "MORNING" -> "上午场";
            case "AFTERNOON" -> "下午场";
            case "EVENING" -> "夜场";
            default -> slot;
        };
    }

    private static BigDecimal decimalOf(Object v) {
        if (v == null) return null;
        try {
            return new BigDecimal(String.valueOf(v));
        } catch (Exception e) {
            return null;
        }
    }

    private String toJson(Object o) {
        try {
            return objectMapper.writeValueAsString(o);
        } catch (Exception e) {
            return null;
        }
    }
}
