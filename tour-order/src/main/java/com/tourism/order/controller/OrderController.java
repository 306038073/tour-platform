package com.tourism.order.controller;

import com.tourism.common.exception.BizException;
import com.tourism.common.result.R;
import com.tourism.common.security.UserContext;
import com.tourism.order.dto.CreateOrderRequest;
import com.tourism.order.dto.OrderDetailVO;
import com.tourism.order.dto.RefundRequest;
import com.tourism.order.entity.Refund;
import com.tourism.order.entity.UserCoupon;
import com.tourism.order.service.CouponService;
import com.tourism.order.service.OrderService;
import com.tourism.order.service.RefundService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 用户端订单接口（/api/v1/order/**，均需登录）。
 * 订单只能看/操作自己的（网关注入 X-User-Id，这里取 UserContext.userId()）。
 */
@RestController
@RequestMapping("/api/v1/order")
public class OrderController {

    private final OrderService orderService;
    private final RefundService refundService;
    private final CouponService couponService;

    public OrderController(OrderService orderService, RefundService refundService, CouponService couponService) {
        this.orderService = orderService;
        this.refundService = refundService;
        this.couponService = couponService;
    }

    private Long uid() {
        Long id = UserContext.userId();
        if (id == null) throw new BizException(401, "请先登录");
        return id;
    }

    /** 下单 */
    @PostMapping("/create")
    public R<OrderDetailVO> create(@Valid @RequestBody CreateOrderRequest req) {
        return R.ok(orderService.create(uid(), req));
    }

    /** 模拟支付 */
    @PostMapping("/pay/{orderNo}")
    public R<OrderDetailVO> pay(@PathVariable String orderNo, @RequestParam(required = false, defaultValue = "MOCK") String channel) {
        return R.ok(orderService.pay(uid(), orderNo, channel));
    }

    /** 取消订单（仅待支付） */
    @PostMapping("/cancel/{orderNo}")
    public R<OrderDetailVO> cancel(@PathVariable String orderNo) {
        return R.ok(orderService.cancel(uid(), orderNo));
    }

    /** 订单详情 */
    @GetMapping("/{orderNo}")
    public R<OrderDetailVO> detail(@PathVariable String orderNo) {
        return R.ok(orderService.detail(uid(), UserContext.isAdmin(), orderNo));
    }

    /** 我的订单（分页） */
    @GetMapping("/list")
    public R<Map<String, Object>> list(@RequestParam(required = false) Integer status,
                                       @RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "10") int size) {
        return R.ok(orderService.myOrders(uid(), status, page, size));
    }

    // ---------- 优惠券 ----------

    /** 可领取的券模板（用户端） */
    @GetMapping("/coupon/available")
    public R<List<com.tourism.order.entity.CouponTemplate>> availableCoupons() {
        return R.ok(couponService.publicTemplates());
    }

    /** 领券 */
    @PostMapping("/coupon/receive/{templateId}")
    public R<UserCoupon> receive(@PathVariable Long templateId) {
        return R.ok(couponService.receive(uid(), templateId));
    }

    /** 我的券（status 可选 0 未使用 1 已使用 2 已过期） */
    @GetMapping("/coupon/my")
    public R<List<UserCoupon>> myCoupons(@RequestParam(required = false) Integer status) {
        return R.ok(couponService.myCoupons(uid(), status));
    }

    /** 试算：这张券能减多少（下单前给用户看） */
    @GetMapping("/coupon/try")
    public R<Map<String, Object>> tryCoupon(@RequestParam Long userCouponId, @RequestParam String amount) {
        java.math.BigDecimal total;
        try {
            total = new java.math.BigDecimal(amount);
        } catch (Exception e) {
            throw new BizException(400, "金额格式不正确");
        }
        java.math.BigDecimal off = couponService.calcDiscount(uid(), userCouponId, total);
        return R.ok(Map.of("discount", off, "payAmount", total.subtract(off).max(java.math.BigDecimal.ZERO)));
    }

    // ---------- 退款 ----------

    /** 申请退款 */
    @PostMapping("/refund/apply")
    public R<Refund> applyRefund(@Valid @RequestBody RefundRequest req) {
        return R.ok(refundService.apply(uid(), req.getOrderNo(), req.getReason()));
    }

    /** 我的退款申请 */
    @GetMapping("/refund/my")
    public R<List<Refund>> myRefunds() {
        return R.ok(refundService.myRefunds(uid()));
    }
}
