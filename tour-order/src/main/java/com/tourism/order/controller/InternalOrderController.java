package com.tourism.order.controller;

import com.tourism.common.result.R;
import com.tourism.order.dto.CreateOrderRequest;
import com.tourism.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 内部订单接口（/internal/**）：只允许带正确 X-Internal-Token 的服务间调用（InternalTokenFilter 校验；网关不转发 /internal）。
 * 当前使用方：tour-marketing 的秒杀/拼团（以营销价下单并立即模拟支付）。
 */
@RestController
public class InternalOrderController {

    private final OrderService orderService;

    public InternalOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * 内部下单+支付。请求头 X-Internal-User 为下单用户 id（由营销服务透传，来自网关鉴权后的 X-User-Id）。
     * body 同 CreateOrderRequest，额外允许 priceOverride（营销价）。
     */
    @PostMapping("/internal/order/create-and-pay")
    public R<Map<String, Object>> createAndPay(@RequestHeader(value = "X-Internal-User", required = false) Long userId,
                                               @Valid @RequestBody CreateOrderRequest req) {
        if (userId == null) return R.fail(400, "缺少 X-Internal-User");
        // 空字符串字段清理（避免覆盖有效值）
        return R.ok(orderService.internalCreateAndPay(userId, req));
    }
}
