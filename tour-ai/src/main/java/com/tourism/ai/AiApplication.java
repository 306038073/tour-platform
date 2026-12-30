package com.tourism.ai;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * ai 服务启动类（AI 行程规划 / 语音导游 / 运营助手 / AI 网关三件套）。
 */
@SpringBootApplication(scanBasePackages = {"com.tourism.ai", "com.tourism.common"})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.tourism.ai.feign")
@EnableScheduling
@MapperScan("com.tourism.ai.mapper")
public class AiApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiApplication.class, args);
    }
}
