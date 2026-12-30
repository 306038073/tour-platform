package com.tourism.marketing.config;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

/** Feign 内部调用：带 X-External-Token（订单服务用）与用户身份头（代下单时透传）。 */
public class FeignConfig {

    @Value("${marketing.internal-token:tour-internal-dev-2026}")
    private String internalToken;

    @Bean
    public RequestInterceptor internalTokenInterceptor() {
        return template -> {
            template.header("X-Internal-Token", internalToken);
        };
    }
}
