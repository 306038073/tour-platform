package com.tourism.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.tourism.common.security.JwtProperties;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * user 服务启动类。
 */
@SpringBootApplication(scanBasePackages = {"com.tourism.user", "com.tourism.common"})
@EnableDiscoveryClient
@EnableConfigurationProperties(JwtProperties.class)
public class UserApplication {

    public static void main(String[] args) {
        SpringApplication.run(UserApplication.class, args);
    }
}
