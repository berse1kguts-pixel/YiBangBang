package com.ybb.mes.common.storage;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.InputStream;
import java.util.Map;

/**
 * 文件上传请求对象（封装输入流与元数据，消除散装长参数）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UploadRequest {

    /**
     * 数据输入流 (必填)
     */
    private InputStream inputStream;

    /**
     * 对象存储唯一键 / 相对路径 (如 1001/product/202611/uuid.png)
     */
    private String objectKey;

    /**
     * 原始文件名 (如 style_sample.png)
     */
    private String originalFilename;

    /**
     * 文件 Content-Type (如 image/png, application/pdf)
     */
    private String contentType;

    /**
     * 文件大小（字节，未知可设为 -1）
     */
    @Builder.Default
    private long size = -1L;

    /**
     * 租户标识 (可选，缺省自动从 AuthContext 提取)
     */
    private String tenantId;

    /**
     * 业务分类 (如 product-款式, cad-唛架, doc-工艺单, qc-质检, avatar-头像)
     */
    private String category;

    /**
     * 自定义扩展元数据 (可选)
     */
    private Map<String, String> metadata;
}
