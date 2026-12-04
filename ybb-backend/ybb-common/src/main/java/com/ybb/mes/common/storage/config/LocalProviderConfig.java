package com.ybb.mes.common.storage.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 本地物理磁盘存储专属配置实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LocalProviderConfig implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 本地物理存储根目录
     */
    @Builder.Default
    private String uploadDir = "/data/ybb-mes/uploads";

    /**
     * Nginx 或 WebMvc 静态访问前缀
     */
    @Builder.Default
    private String pathPrefix = "/uploads";
}
