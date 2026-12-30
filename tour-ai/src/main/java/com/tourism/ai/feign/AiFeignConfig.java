package com.tourism.ai.feign;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

/**
 * AI 服务调其他服务时带上内部密钥头（与 order 一致）；注意不要加 @Configuration（只给本包 Feign 客户端用）。
 */
public class AiFeignConfig {

    @Value("${ai.internal-token:tour-internal-dev-2026}")
    private String internalToken;

    @Bean
    public RequestInterceptor internalTokenInterceptor() {
        return template -> template.header("X-Internal-Token", internalToken);
    }
}
