package com.tourism.content.config;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

/** Feign 内部调用：带 X-Internal-Token 密钥头（ADR-002）。 */
public class FeignConfig {

    @Value("${content.internal-token:tour-internal-dev-2026}")
    private String internalToken;

    @Bean
    public RequestInterceptor internalTokenInterceptor() {
        return template -> template.header("X-Internal-Token", internalToken);
    }
}
