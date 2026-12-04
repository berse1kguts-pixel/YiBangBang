package com.ybb.mes.common.storage;

import cn.hutool.core.util.StrUtil;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.storage.config.OssProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

/**
 * 对象存储 Provider 抽象基类（沉淀共性逻辑：路径推演、租户上下文提取、参数校验、异常兜底）
 */
@Slf4j
public abstract class AbstractOssProvider implements OssProvider {

    protected final OssProperties ossProperties;

    protected AbstractOssProvider(OssProperties ossProperties) {
        this.ossProperties = ossProperties;
    }

    @Override
    public StorageResult upload(MultipartFile file, String category) {
        if (file == null || file.isEmpty()) {
            throw new BizException("上传文件不能为空");
        }
        String originalFilename = file.getOriginalFilename();
        String tenantId = AuthContext.tenantId();
        String objectKey = StoragePathUtil.buildObjectKey(category, originalFilename);

        try (InputStream in = file.getInputStream()) {
            UploadRequest req = UploadRequest.builder()
                    .inputStream(in)
                    .objectKey(objectKey)
                    .originalFilename(originalFilename)
                    .contentType(file.getContentType())
                    .size(file.getSize())
                    .tenantId(tenantId)
                    .category(category)
                    .build();
            return upload(req);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("[{}] 上传文件异常: {}", getProviderName(), e.getMessage(), e);
            throw new BizException("文件上传失败: " + e.getMessage());
        }
    }

    @Override
    public StorageResult upload(UploadRequest request) {
        if (request == null || request.getInputStream() == null) {
            throw new BizException("上传请求流不能为空");
        }

        // 租户信息缺省自动提取
        if (StrUtil.isBlank(request.getTenantId())) {
            request.setTenantId(AuthContext.tenantId());
        }

        // 对象存储唯一 Key 缺省自动生成
        String objectKey = request.getObjectKey();
        if (StrUtil.isBlank(objectKey)) {
            objectKey = StoragePathUtil.buildObjectKey(request.getCategory(), request.getOriginalFilename());
            request.setObjectKey(objectKey);
        }

        try {
            long actualSize = doUpload(request, objectKey);
            String fileUrl = getUrl(objectKey);
            log.info("[{}] 文件写入成功: key={}, url={}", getProviderName(), objectKey, fileUrl);

            return StorageResult.builder()
                    .fileUrl(fileUrl)
                    .filePath(objectKey)
                    .originalFilename(request.getOriginalFilename())
                    .fileSize(actualSize > 0 ? actualSize : request.getSize())
                    .contentType(request.getContentType())
                    .storageType(StorageType.fromString(getProviderName()))
                    .build();
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("[{}] 写入失败: key={}, msg={}", getProviderName(), objectKey, e.getMessage(), e);
            throw new BizException(getProviderName() + " 存储写入失败: " + e.getMessage());
        }
    }

    @Override
    public InputStream download(String fileUrlOrPath) {
        String objectKey = extractObjectKey(fileUrlOrPath);
        if (StrUtil.isBlank(objectKey)) {
            throw new BizException("目标对象路径不能为空");
        }
        try {
            return doDownload(objectKey);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("[{}] 文件下载读取异常: key={}, msg={}", getProviderName(), objectKey, e.getMessage(), e);
            throw new BizException("文件读取失败: " + e.getMessage());
        }
    }

    @Override
    public void delete(String fileUrlOrPath) {
        String objectKey = extractObjectKey(fileUrlOrPath);
        if (StrUtil.isBlank(objectKey)) {
            return;
        }
        try {
            doDelete(objectKey);
            log.info("[{}] 文件删除成功: key={}", getProviderName(), objectKey);
        } catch (Exception e) {
            log.warn("[{}] 文件删除异常: key={}, msg={}", getProviderName(), objectKey, e.getMessage());
        }
    }

    @Override
    public String getUrl(String objectKey) {
        if (StrUtil.isBlank(objectKey)) {
            return "";
        }
        return doGetUrl(objectKey.replaceAll("^/+", ""));
    }

    /**
     * 抽象子类专用上传方法
     *
     * @return 实际写入的字节大小
     */
    protected abstract long doUpload(UploadRequest request, String objectKey) throws Exception;

    /**
     * 抽象子类专用下载方法
     */
    protected abstract InputStream doDownload(String objectKey) throws Exception;

    /**
     * 抽象子类专用删除方法
     */
    protected abstract void doDelete(String objectKey) throws Exception;

    /**
     * 抽象子类计算对外部署的访问 URL
     */
    protected abstract String doGetUrl(String objectKey);

    /**
     * 统一从完整 URL 或复合路径中剥离出相对 objectKey
     */
    protected abstract String extractObjectKey(String fileUrlOrPath);
}
