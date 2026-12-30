package com.tourism.content;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * content 服务启动类（内容社区：游记/攻略、评价、评论、投诉、审核、敏感词、点赞）。
 */
@SpringBootApplication(scanBasePackages = {"com.tourism.content", "com.tourism.common"})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.tourism.content.feign")
@MapperScan("com.tourism.content.mapper")
public class ContentApplication {
    public static void main(String[] args) {
        SpringApplication.run(ContentApplication.class, args);
    }
}
