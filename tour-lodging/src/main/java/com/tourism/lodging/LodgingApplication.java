package com.tourism.lodging;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * lodging 服务启动类。
 */
@SpringBootApplication(scanBasePackages = {"com.tourism.lodging", "com.tourism.common"})
@EnableDiscoveryClient
public class LodgingApplication {

    public static void main(String[] args) {
        SpringApplication.run(LodgingApplication.class, args);
    }
}
