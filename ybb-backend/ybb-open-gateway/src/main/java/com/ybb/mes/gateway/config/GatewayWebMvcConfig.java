package com.ybb.mes.gateway.config;

import com.ybb.mes.gateway.auth.GatewayOpenApiInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 独立开放网关路由拦截配置
 */
@Configuration
@RequiredArgsConstructor
public class GatewayWebMvcConfig implements WebMvcConfigurer {

    private final GatewayOpenApiInterceptor openApiInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(openApiInterceptor)
                .addPathPatterns("/api/open/v1/**", "/api/open/mcp/**");
    }
}
