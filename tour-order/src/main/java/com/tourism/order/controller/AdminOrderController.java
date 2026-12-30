package com.tourism.order.controller;

import com.tourism.common.exception.BizException;
import com.tourism.common.result.R;
import com.tourism.common.security.UserContext;
import com.tourism.order.dto.CouponSaveRequest;
import com.tourism.order.dto.OrderDetailVO;
import com.tourism.order.dto.RefundRequest;
import com.tourism.order.dto.VerifyRequest;
import com.tourism.order.entity.CouponTemplate;
import com.tourism.order.entity.QueueTicket;
import com.tourism.order.entity.Refund;
import com.tourism.order.entity.TicketCode;
import com.tourism.order.service.CouponService;
import com.tourism.order.service.OrderService;
import com.tourism.order.service.QueueService;
import com.tourism.order.service.RefundService;
import com.tourism.order.service.VerifyService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 管理端订单接口（/api/v1/order/admin/**，网关要求 ADMIN 角色）。
 */
@RestController
@RequestMapping("/api/v1/order/admin")
public class AdminOrderController {

    private final OrderService orderService;
    private final VerifyService verifyService;
    private final RefundService refundService;
    private final CouponService couponService;
    private final QueueService queueService;

    public AdminOrderController(OrderService orderService, VerifyService verifyService, RefundService refundService,
                                CouponService couponService, QueueService queueService) {
        this.orderService = orderService;
        this.verifyService = verifyService;
        this.refundService = refundService;
        this.couponService = couponService;
        this.queueService = queueService;
    }

    private String operator() {
        return UserContext.role() + "-" + UserContext.userId();
    }

    // ---------- 订单 ----------

    @GetMapping("/list")
    public R<Map<String, Object>> list(@RequestParam(required = false) Integer status,
                                       @RequestParam(required = false) String orderType,
                                       @RequestParam(required = false) Long userId,
                                       @RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "10") int size) {
        return R.ok(orderService.adminOrders(status, orderType, userId, page, size));
    }

    @GetMapping("/stats")
    public R<Map<String, Object>> stats() {
        return R.ok(orderService.stats());
    }

    @GetMapping("/detail/{orderNo}")
    public R<OrderDetailVO> detail(@PathVariable String orderNo) {
        return R.ok(orderService.detail(null, true, orderNo));
    }

    /** 强制关闭待支付订单（释放库存 + 返券） */
    @PostMapping("/close/{orderNo}")
    public R<OrderDetailVO> close(@PathVariable String orderNo) {
        return R.ok(orderService.adminClose(orderNo));
    }

    /** 手动触发一次超时关闭（调试用） */
    @PostMapping("/close-expired")
    public R<Map<String, Object>> closeExpired() {
        return R.ok(Map.of("closed", orderService.closeExpired()));
    }

    // ---------- 核销 ----------

    /** 核销票码 */
    @PostMapping("/verify")
    public R<Map<String, Object>> verify(@Valid @RequestBody VerifyRequest req) {
        return R.ok(verifyService.verify(req.getCode(), operator()));
    }

    @GetMapping("/verify/order/{orderNo}")
    public R<List<TicketCode>> codesOfOrder(@PathVariable String orderNo) {
        return R.ok(verifyService.codesOfOrder(orderNo));
    }

    @GetMapping("/verify/recent")
    public R<List<TicketCode>> recent(@RequestParam(defaultValue = "20") int limit) {
        return R.ok(verifyService.recentVerified(limit));
    }

    // ---------- 退款 ----------

    @GetMapping("/refund/list")
    public R<List<Refund>> refundList(@RequestParam(required = false) Integer status) {
        return R.ok(refundService.adminList(status));
    }

    @PostMapping("/refund/approve/{refundNo}")
    public R<Refund> approve(@PathVariable String refundNo, @RequestBody(required = false) RefundRequest req) {
        return R.ok(refundService.approve(refundNo, operator(), req == null ? null : req.getAuditRemark()));
    }

    @PostMapping("/refund/reject/{refundNo}")
    public R<Refund> reject(@PathVariable String refundNo, @RequestBody(required = false) RefundRequest req) {
        return R.ok(refundService.reject(refundNo, operator(), req == null ? null : req.getAuditRemark()));
    }

    @GetMapping("/refund/stats")
    public R<Map<String, Object>> refundStats() {
        return R.ok(refundService.stats());
    }

    // ---------- 优惠券 ----------

    @GetMapping("/coupon/list")
    public R<List<CouponTemplate>> coupons() {
        return R.ok(couponService.adminTemplates());
    }

    @PostMapping("/coupon/save")
    public R<CouponTemplate> save(@Valid @RequestBody CouponSaveRequest req) {
        return R.ok(couponService.saveTemplate(req));
    }

    @PostMapping("/coupon/delete/{id}")
    public R<Void> delete(@PathVariable Long id) {
        couponService.deleteTemplate(id);
        return R.ok();
    }

    @GetMapping("/coupon/stats")
    public R<Map<String, Object>> couponStats() {
        return R.ok(couponService.stats());
    }

    // ---------- 排队 ----------

    @PostMapping("/queue/call")
    public R<QueueTicket> callNext(@RequestParam Long scenicId) {
        QueueTicket q = queueService.callNext(scenicId);
        if (q == null) throw new BizException(400, "当前没有等待中的排队号");
        return R.ok(q);
    }

    @GetMapping("/queue/list")
    public R<List<QueueTicket>> queueList(@RequestParam Long scenicId) {
        return R.ok(queueService.list(scenicId));
    }
}
