package com.ybb.mes.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * 独立常驻开放平台网关启动类 (ybb-open-gateway)
 * <p>统一承接 OpenAPI v1、AI MCP Server、OAuth 2.0 鉴权与车间吊挂数采；
 * 与业务后台 (ybb-bootstrap) 完全进程隔离，业务后台发版重启时本服务 0 中断。
 */
@SpringBootApplication
@ComponentScan(basePackages = {
        "com.ybb.mes.gateway",
        "com.ybb.mes.common.crypto",
        "com.ybb.mes.common.open",
        "com.ybb.mes.common.auth"
})
public class OpenGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(OpenGatewayApplication.class, args);
    }
}
