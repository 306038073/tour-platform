package com.tourism.common.config;

import com.tourism.common.security.UserContextInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 给每个引了 tour-common 的 MVC 服务自动注册“用户身份读取拦截器”。
 * 网关是 WebFlux，不会加载这个类，所以加了 @ConditionalOnWebApplication(type = SERVLET)。
 * 不用在各服务里手动 @Import。
 */
@Configuration
@org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication(
        type = org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication.Type.SERVLET)
public class WebUserContextConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new UserContextInterceptor()).addPathPatterns("/**");
    }
}
