package com.tourism.order;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * order 服务启动类（交易：订单 / 支付 / 核销 / 退款 / 排队 / 优惠券）。
 */
@SpringBootApplication(scanBasePackages = {"com.tourism.order", "com.tourism.common"})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.tourism.order.feign")
@EnableScheduling
@MapperScan("com.tourism.order.mapper")
public class OrderApplication {
    public static void main(String[] args) {
        SpringApplication.run(OrderApplication.class, args);
    }
}
