package com.ybb.mes.common.storage;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

/**
 * 对象存储 Provider SPI 核心接口
 */
public interface OssProvider {

    /**
     * Provider 唯一标识名 (如 seaweed, local, s3, minio)
     */
    String getProviderName();

    /**
     * MultipartFile 便捷上传
     *
     * @param file     上传的 Spring MVC 文件对象
     * @param category 业务分类 (product, cad, doc, qc, avatar, common)
     * @return 存储结果
     */
    StorageResult upload(MultipartFile file, String category);

    /**
     * 结构化请求实体上传（核心规范方法）
     *
     * @param request 包含输入流、文件名、类型、租户等信息的结构化请求对象
     * @return 存储结果
     */
    StorageResult upload(UploadRequest request);

    /**
     * 读取文件输入流
     *
     * @param fileUrlOrPath 文件 URL 或相对路径
     * @return 输入流
     */
    InputStream download(String fileUrlOrPath);

    /**
     * 删除文件
     *
     * @param fileUrlOrPath 文件 URL 或相对路径
     */
    void delete(String fileUrlOrPath);

    /**
     * 根据相对 objectKey 计算对外可访问的完整 URL
     *
     * @param objectKey 对象键
     * @return 完整访问 URL
     */
    String getUrl(String objectKey);
}
