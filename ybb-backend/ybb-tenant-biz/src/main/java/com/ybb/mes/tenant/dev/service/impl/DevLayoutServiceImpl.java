package com.ybb.mes.tenant.dev.service.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.tenant.dev.mapper.DevLayoutCraftImageMapper;
import com.ybb.mes.tenant.dev.mapper.DevLayoutStyleDescMapper;
import com.ybb.mes.tenant.dev.mapper.DevProductDevelopmentMapper;
import com.ybb.mes.tenant.dev.model.dto.DevCraftImageSaveReq;
import com.ybb.mes.tenant.dev.model.dto.DevLayoutSaveReq;
import com.ybb.mes.tenant.dev.model.entity.DevLayoutCraftImage;
import com.ybb.mes.tenant.dev.model.entity.DevLayoutStyleDesc;
import com.ybb.mes.tenant.dev.model.entity.DevProductDevelopment;
import com.ybb.mes.tenant.dev.service.DevLayoutService;
import com.ybb.mes.tenant.dev.service.DevProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DevLayoutServiceImpl implements DevLayoutService {

    private final DevLayoutStyleDescMapper layoutMapper;
    private final DevLayoutCraftImageMapper imageMapper;
    private final DevProductDevelopmentMapper projectMapper;
    private final DevProjectService projectService;

    @Override
    public DevLayoutStyleDesc get(Long projectId) {
        projectService.require(projectId);
        return findLayout(projectId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DevLayoutStyleDesc save(DevLayoutSaveReq req) {
        if (req.getProjectId() == null) {
            throw new BizException("projectId 不能为空");
        }
        projectService.require(req.getProjectId());
        String tenantId = AuthContext.tenantId();
        LocalDateTime now = LocalDateTime.now();

        DevLayoutStyleDesc layout = findLayout(req.getProjectId());
        if (layout == null) {
            layout = new DevLayoutStyleDesc();
            layout.setTenantId(tenantId);
            layout.setProductDevelopmentId(req.getProjectId());
            layout.setCadConvertStatus(DevLayoutStyleDesc.CONVERT_NONE);
            layout.setCreatedTime(now);
        }
        layout.setSilhouette(req.getSilhouette());
        layout.setFabricFeature(req.getFabricFeature());
        layout.setCraftRequirement(req.getCraftRequirement());
        layout.setCraftDescRich(req.getCraftDescRich());
        layout.setSizeParams(req.getSizeParams() == null ? null : JSON.toJSONString(req.getSizeParams()));
        layout.setUpdatedTime(now);

        if (layout.getId() == null) {
            layoutMapper.insert(layout);
        } else {
            layoutMapper.updateById(layout);
        }

        // 制版说明一旦保存，主项目即标记为已制版
        DevProductDevelopment upd = new DevProductDevelopment();
        upd.setId(req.getProjectId());
        upd.setIsPattern(1);
        upd.setPatternTime(now);
        upd.setUpdatedTime(now);
        projectMapper.updateById(upd);
        return layout;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitReview(Long projectId) {
        DevProductDevelopment project = projectService.require(projectId);
        if (findLayout(projectId) == null) {
            throw new BizException("请先保存款式说明与工艺要求，再提交审版");
        }
        if (DevProductDevelopment.REVIEW_APPROVED.equals(project.getReviewStatus())) {
            throw new BizException("该项目审版已通过，无需重复提交");
        }
        DevProductDevelopment upd = new DevProductDevelopment();
        upd.setId(projectId);
        upd.setReviewStatus(DevProductDevelopment.REVIEW_PENDING);
        upd.setUpdatedTime(LocalDateTime.now());
        projectMapper.updateById(upd);
    }

    @Override
    public List<DevLayoutCraftImage> craftImages(Long projectId) {
        projectService.require(projectId);
        return imageMapper.selectList(Wrappers.<DevLayoutCraftImage>lambdaQuery()
                .eq(DevLayoutCraftImage::getTenantId, AuthContext.tenantId())
                .eq(DevLayoutCraftImage::getProductDevelopmentId, projectId)
                .orderByAsc(DevLayoutCraftImage::getSortOrder)
                .orderByAsc(DevLayoutCraftImage::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveCraftImage(DevCraftImageSaveReq req) {
        if (req.getProjectId() == null || StrUtil.isBlank(req.getImageUrl())) {
            throw new BizException("projectId 与 imageUrl 不能为空");
        }
        projectService.require(req.getProjectId());
        DevLayoutCraftImage image = new DevLayoutCraftImage();
        image.setTenantId(AuthContext.tenantId());
        image.setProductDevelopmentId(req.getProjectId());
        image.setImageUrl(req.getImageUrl());
        image.setImageName(req.getImageName());
        image.setSortOrder(req.getSortOrder() == null ? 10 : req.getSortOrder());
        image.setCreatedTime(LocalDateTime.now());
        imageMapper.insert(image);
        return image.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCraftImage(Long imageId) {
        long removed = imageMapper.delete(Wrappers.<DevLayoutCraftImage>lambdaQuery()
                .eq(DevLayoutCraftImage::getId, imageId)
                .eq(DevLayoutCraftImage::getTenantId, AuthContext.tenantId()));
        if (removed == 0) {
            throw new BizException("工艺图纸不存在或无权删除");
        }
    }

    private DevLayoutStyleDesc findLayout(Long projectId) {
        return layoutMapper.selectOne(Wrappers.<DevLayoutStyleDesc>lambdaQuery()
                .eq(DevLayoutStyleDesc::getTenantId, AuthContext.tenantId())
                .eq(DevLayoutStyleDesc::getProductDevelopmentId, projectId)
                .last("LIMIT 1"));
    }
}
