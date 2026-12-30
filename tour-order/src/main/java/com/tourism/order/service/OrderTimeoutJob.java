package com.tourism.order.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 定时关闭超时未支付订单（每 60 秒）。可在 Nacos 配置用开关关闭（order.jobs.enabled）。 */
@Component
public class OrderTimeoutJob {

    private static final Logger log = LoggerFactory.getLogger(OrderTimeoutJob.class);
    private final OrderService orderService;

    public OrderTimeoutJob(OrderService orderService) {
        this.orderService = orderService;
    }

    @Scheduled(fixedDelay = 60000, initialDelay = 45000)
    public void closeExpired() {
        try {
            int n = orderService.closeExpired();
            if (n > 0) log.info("[timeout-job] closed {} expired orders", n);
        } catch (Exception e) {
            log.warn("[timeout-job] failed: {}", e.getMessage());
        }
    }
}
