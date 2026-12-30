package com.tourism.order.config;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

/**
 * 服务间调用统一配置（ADR-002）：
 * 1) 带上内部密钥头 X-Internal-Token（被调服务校验，防止外部绕过网关直接调内部接口）；
 * 2) 不带任何用户 token —— 内部接口不依赖用户身份。
 * 注意：@FeignClient(configuration=...) 指定的配置类是给该 Feign 客户端单独用的，不要加 @Configuration。
 */
public class FeignConfig {

    @Value("${order.internal-token:tour-internal-dev-2026}")
    private String internalToken;

    @Bean
    public RequestInterceptor internalTokenInterceptor() {
        return template -> template.header("X-Internal-Token", internalToken);
    }
}
