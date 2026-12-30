package com.tourism.marketing;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * marketing 服务启动类（营销：满减活动/限时秒杀/拼团/活动位）。
 */
@SpringBootApplication(scanBasePackages = {"com.tourism.marketing", "com.tourism.common"})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.tourism.marketing.feign")
@EnableScheduling
@MapperScan("com.tourism.marketing.mapper")
public class MarketingApplication {
    public static void main(String[] args) {
        SpringApplication.run(MarketingApplication.class, args);
    }
}
