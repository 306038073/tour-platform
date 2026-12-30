package com.tourism.marketing.feign;

import com.tourism.common.result.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.Map;

/** 调 tour-order 内部下单接口（秒杀/拼团用：以指定用户身份创建订单 + 立即支付，以锁定库存/票码）。 */
@FeignClient(name = "tour-order", contextId = "marketingOrderClient",
        configuration = com.tourism.marketing.config.FeignConfig.class)
public interface OrderClient {

    /** 内部下单+支付：body = { userId, orderType, items[{bizId,useDate,slot,quantity}], contactName, contactPhone, remark, priceOverride? } */
    @PostMapping("/internal/order/create-and-pay")
    R<Map<String, Object>> createAndPay(@RequestHeader("X-Internal-User") Long userId, @RequestBody Map<String, Object> body);
}
