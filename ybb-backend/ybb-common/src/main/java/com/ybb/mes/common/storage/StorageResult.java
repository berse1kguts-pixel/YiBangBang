package com.ybb.mes.common.storage;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 文件存储与上传结果 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StorageResult implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 完整可直接访问的 URL 路径
     */
    private String fileUrl;

    /**
     * 相对存储路径 / 对象唯一 Key（持久化到数据库中的相对值，如 1001/product/202611/uuid.png）
     */
    private String filePath;

    /**
     * 原始上传文件名
     */
    private String originalFilename;

    /**
     * 文件大小（字节）
     */
    private Long fileSize;

    /**
     * 文件 Content-Type
     */
    private String contentType;

    /**
     * 实际存储引擎类型 (SEAWEED, LOCAL, S3)
     */
    private StorageType storageType;
}
