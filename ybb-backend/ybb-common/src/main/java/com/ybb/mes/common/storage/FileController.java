package com.ybb.mes.common.storage;

import com.ybb.mes.common.result.R;
import com.ybb.mes.common.storage.config.OssProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * 统一对象存储 OSS 控制器
 */
@Tag(name = "通用 - 文件与对象存储")
@RestController
@RequestMapping("/api/file")
@RequiredArgsConstructor
public class FileController {

    private final OssTemplate ossTemplate;
    private final OssProperties ossProperties;

    @Operation(summary = "统一文件上传（按租户与业务大类隔离，支持指定 Provider）")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<StorageResult> upload(
            @Parameter(description = "待上传文件") @RequestPart("file") MultipartFile file,
            @Parameter(description = "业务分类: product(款式图), cad(唛架图), doc(工艺单), qc(质检拍照), avatar(头像), common(通用)")
            @RequestParam(value = "category", defaultValue = "common") String category,
            @Parameter(description = "指定存储 Provider (可选: seaweed, local, s3, 缺省使用系统默认 Provider)")
            @RequestParam(value = "provider", required = false) String provider) {

        OssProvider targetProvider = ossTemplate.getProvider(provider);
        StorageResult result = targetProvider.upload(file, category);
        return R.ok(result);
    }

    @Operation(summary = "删除文件")
    @DeleteMapping
    public R<Void> delete(@Parameter(description = "文件完整URL或相对Key") @RequestParam("fileUrl") String fileUrl) {
        ossTemplate.delete(fileUrl);
        return R.ok();
    }

    @Operation(summary = "查询当前 OSS Provider 配置状态")
    @GetMapping("/storage-info")
    public R<Map<String, Object>> getStorageInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("activeProvider", ossTemplate.getProviderName());
        info.put("configuredProvider", ossProperties.getActiveProvider());
        info.put("domain", ossProperties.getDomain());
        info.put("availableProviders", ossTemplate.getAllProviders().keySet());
        info.put("seaweedFilerUrl", ossProperties.getSeaweed().getFilerUrl());
        info.put("seaweedBucket", ossProperties.getSeaweed().getBucket());
        info.put("localPathPrefix", ossProperties.getLocal().getPathPrefix());
        return R.ok(info);
    }
}
