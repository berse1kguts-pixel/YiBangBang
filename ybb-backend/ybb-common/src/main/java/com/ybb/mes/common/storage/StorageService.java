package com.ybb.mes.common.storage;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

/**
 * 统一多文件存储服务接口
 */
public interface StorageService {

    /**
     * 获取当前存储实现类型
     */
    StorageType getStorageType();

    /**
     * 上传 Spring MVC MultipartFile
     *
     * @param file     上传文件对象
     * @param category 业务大类（如 product-款式图, cad-唛架图, doc-工艺单, qc-质检, avatar-头像）
     * @return 存储结果
     */
    StorageResult upload(MultipartFile file, String category);

    /**
     * 结构化对象上传（封装输入流与元数据实体）
     *
     * @param request 上传请求实体
     * @return 存储结果
     */
    StorageResult upload(UploadRequest request);

    /**
     * 下载或读取文件流
     *
     * @param fileUrlOrPath 完整 URL 或相对路径
     * @return 文件输入流
     */
    InputStream download(String fileUrlOrPath);

    /**
     * 删除文件
     *
     * @param fileUrlOrPath 完整 URL 或相对路径
     */
    void delete(String fileUrlOrPath);
}
