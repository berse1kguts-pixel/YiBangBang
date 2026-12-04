package com.ybb.mes.tenant.integration.webcad;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.storage.OssTemplate;
import com.ybb.mes.common.storage.StorageResult;
import com.ybb.mes.tenant.integration.webcad.sdk.dto.CadConvertParams;
import com.ybb.mes.tenant.dev.mapper.DevLayoutStyleDescMapper;
import com.ybb.mes.tenant.dev.model.entity.DevLayoutStyleDesc;
import com.ybb.mes.tenant.dev.service.DevProjectService;
import com.ybb.mes.tenant.support.CadCredentialProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * WebCAD 业务编排：上传 CAD 原图 -> 转码 OCF -> 回写制版说明 -> 返回网页预览地址。
 *
 * <p>调用链（对应设计文档 7.4）：
 * Controller -> CadPreviewService -> CadCredentialProvider.load(tenantId)
 *            -> CadGatewayClient (纯 SDK) -> 华为云 WebCAD 网关 -> 预览地址落库。
 *
 * <p>降级策略：无论转码成功与否，原图 URL 都会先落库；未配置 / 转码失败时
 * 状态置 FAILED 并给出明确原因，版师工作台仍可展示原图与工艺信息。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CadPreviewService {

    private final OssTemplate ossTemplate;
    private final CadCredentialProvider credentialProvider;
    private final CadGatewayClient gatewayClient;
    private final DevLayoutStyleDescMapper layoutMapper;
    private final DevProjectService projectService;

    public DevLayoutStyleDesc uploadAndConvert(Long projectId, MultipartFile file) {
        if (projectId == null || file == null || file.isEmpty()) {
            throw new BizException("请选择要上传的 CAD 图纸并指定开发项目");
        }
        projectService.require(projectId);
        String original = StrUtil.nullToEmpty(file.getOriginalFilename());
        String format = ext(original);
        if (!"dwg".equals(format) && !"dxf".equals(format)) {
            throw new BizException("仅支持 .dwg / .dxf 格式的 CAD 图纸");
        }

        String tenantId = AuthContext.tenantId();
        StorageResult stored = ossTemplate.getProvider().upload(file, "cad");
        if (stored == null || StrUtil.isBlank(stored.getFileUrl())) {
            throw new BizException("CAD 图纸上传失败，未取得访问地址");
        }

        DevLayoutStyleDesc layout = upsertLayout(tenantId, projectId, stored.getFileUrl());
        try {
            String ocfUrl = gatewayClient.convert(
                    credentialProvider.load(tenantId),
                    CadConvertParams.builder()
                            .fileUrl(stored.getFileUrl())
                            .fileName(original)
                            .build());
            layout.setCadOcfUrl(ocfUrl);
            layout.setCadConvertStatus(DevLayoutStyleDesc.CONVERT_SUCCESS);
            layout.setUpdatedTime(LocalDateTime.now());
            layoutMapper.updateById(layout);
            log.info("[WebCAD] 转码成功 projectId={} file={} ocf={}", projectId, original, ocfUrl);
            return layout;
        } catch (Exception e) {
            layout.setCadConvertStatus(DevLayoutStyleDesc.CONVERT_FAILED);
            layout.setUpdatedTime(LocalDateTime.now());
            layoutMapper.updateById(layout);
            log.warn("[WebCAD] 转码失败 projectId={} file={} err={}", projectId, original, e.getMessage());
            throw new BizException("CAD 原图已保存，但在线转码失败：" + e.getMessage());
        }
    }

    private DevLayoutStyleDesc upsertLayout(String tenantId, Long projectId, String cadFileUrl) {
        DevLayoutStyleDesc layout = layoutMapper.selectOne(Wrappers.<DevLayoutStyleDesc>lambdaQuery()
                .eq(DevLayoutStyleDesc::getTenantId, tenantId)
                .eq(DevLayoutStyleDesc::getProductDevelopmentId, projectId)
                .last("LIMIT 1"));
        LocalDateTime now = LocalDateTime.now();
        if (layout == null) {
            layout = new DevLayoutStyleDesc();
            layout.setTenantId(tenantId);
            layout.setProductDevelopmentId(projectId);
            layout.setCreatedTime(now);
        }
        layout.setCadFileUrl(cadFileUrl);
        layout.setCadConvertStatus(DevLayoutStyleDesc.CONVERT_CONVERTING);
        layout.setUpdatedTime(now);
        if (layout.getId() == null) {
            layoutMapper.insert(layout);
        } else {
            layoutMapper.updateById(layout);
        }
        return layout;
    }

    private String ext(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
