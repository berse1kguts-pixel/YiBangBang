package com.ybb.mes.tenant.open.config;

import com.ybb.mes.tenant.open.auth.OpenApiInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 开放中心与 MCP 路由拦截配置
 */
@Configuration
@RequiredArgsConstructor
public class OpenWebMvcConfig implements WebMvcConfigurer {

    private final OpenApiInterceptor openApiInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(openApiInterceptor)
                .addPathPatterns("/api/open/v1/**", "/api/open/mcp/**");
    }
}
