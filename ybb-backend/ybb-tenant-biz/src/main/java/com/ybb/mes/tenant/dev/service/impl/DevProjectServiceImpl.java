package com.ybb.mes.tenant.dev.service.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.constant.DevConstants;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.tenant.dev.mapper.DevDesignReviewMapper;
import com.ybb.mes.tenant.dev.mapper.DevFirmPricingMapper;
import com.ybb.mes.tenant.dev.mapper.DevLayoutCraftImageMapper;
import com.ybb.mes.tenant.dev.mapper.DevLayoutStyleDescMapper;
import com.ybb.mes.tenant.dev.mapper.DevProductDevelopmentMapper;
import com.ybb.mes.tenant.dev.model.dto.DevLayoutSaveReq;
import com.ybb.mes.tenant.dev.model.dto.DevPricingSaveReq;
import com.ybb.mes.tenant.dev.model.dto.DevProjectSaveReq;
import com.ybb.mes.tenant.dev.model.entity.DevProductDevelopment;
import com.ybb.mes.tenant.dev.model.vo.DevProjectDetailVO;
import com.ybb.mes.tenant.dev.service.DevProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DevProjectServiceImpl implements DevProjectService {

    private final DevProductDevelopmentMapper projectMapper;
    private final DevLayoutStyleDescMapper layoutMapper;
    private final DevLayoutCraftImageMapper imageMapper;
    private final DevDesignReviewMapper reviewMapper;
    private final DevFirmPricingMapper pricingMapper;

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyyMM");

    @Override
    public PageResult<DevProductDevelopment> page(long current, long size, String developWave,
                                                  String reviewStatus, String keyword) {
        String tenantId = AuthContext.tenantId();
        IPage<DevProductDevelopment> page = projectMapper.selectPage(new Page<>(current, size),
                Wrappers.<DevProductDevelopment>lambdaQuery()
                        .eq(DevProductDevelopment::getTenantId, tenantId)
                        .eq(StrUtil.isNotBlank(developWave), DevProductDevelopment::getDevelopWave, developWave)
                        .eq(StrUtil.isNotBlank(reviewStatus), DevProductDevelopment::getReviewStatus, reviewStatus)
                        .and(StrUtil.isNotBlank(keyword), w -> w
                                .like(DevProductDevelopment::getProjectNo, keyword)
                                .or().like(DevProductDevelopment::getProjectName, keyword)
                                .or().like(DevProductDevelopment::getStyleNo, keyword))
                        .orderByDesc(DevProductDevelopment::getCreatedTime)
                        .orderByDesc(DevProductDevelopment::getId));
        return PageResult.of(page);
    }

    @Override
    public DevProjectDetailVO detail(Long id) {
        DevProductDevelopment project = require(id);
        String tenantId = project.getTenantId();
        Long projectId = project.getId();

        DevProjectDetailVO vo = new DevProjectDetailVO();
        vo.setProject(project);
        vo.setReferenceImages(parseList(project.getReferenceImages(), String.class));
        vo.setLayout(layoutMapper.selectOne(Wrappers.<com.ybb.mes.tenant.dev.model.entity.DevLayoutStyleDesc>lambdaQuery()
                .eq(com.ybb.mes.tenant.dev.model.entity.DevLayoutStyleDesc::getTenantId, tenantId)
                .eq(com.ybb.mes.tenant.dev.model.entity.DevLayoutStyleDesc::getProductDevelopmentId, projectId)
                .last("LIMIT 1")));
        if (vo.getLayout() != null && StrUtil.isNotBlank(vo.getLayout().getSizeParams())) {
            vo.setSizeParams(parseList(vo.getLayout().getSizeParams(), DevLayoutSaveReq.SizeParam.class));
        }
        vo.setCraftImages(imageMapper.selectList(Wrappers.<com.ybb.mes.tenant.dev.model.entity.DevLayoutCraftImage>lambdaQuery()
                .eq(com.ybb.mes.tenant.dev.model.entity.DevLayoutCraftImage::getTenantId, tenantId)
                .eq(com.ybb.mes.tenant.dev.model.entity.DevLayoutCraftImage::getProductDevelopmentId, projectId)
                .orderByAsc(com.ybb.mes.tenant.dev.model.entity.DevLayoutCraftImage::getSortOrder)
                .orderByAsc(com.ybb.mes.tenant.dev.model.entity.DevLayoutCraftImage::getId)));
        vo.setReviews(reviewMapper.selectList(Wrappers.<com.ybb.mes.tenant.dev.model.entity.DevDesignReview>lambdaQuery()
                .eq(com.ybb.mes.tenant.dev.model.entity.DevDesignReview::getTenantId, tenantId)
                .eq(com.ybb.mes.tenant.dev.model.entity.DevDesignReview::getProductDevelopmentId, projectId)
                .orderByDesc(com.ybb.mes.tenant.dev.model.entity.DevDesignReview::getCreatedTime)));

        com.ybb.mes.tenant.dev.model.entity.DevFirmPricing pricing = pricingMapper.selectOne(
                Wrappers.<com.ybb.mes.tenant.dev.model.entity.DevFirmPricing>lambdaQuery()
                        .eq(com.ybb.mes.tenant.dev.model.entity.DevFirmPricing::getTenantId, tenantId)
                        .eq(com.ybb.mes.tenant.dev.model.entity.DevFirmPricing::getProductDevelopmentId, projectId));
        vo.setPricing(pricing);
        if (pricing != null) {
            vo.setFabricBom(parseList(pricing.getFabricBomJson(), DevPricingSaveReq.BomItem.class));
            vo.setAccessoryBom(parseList(pricing.getAccessoryBomJson(), DevPricingSaveReq.BomItem.class));
            vo.setStyleColors(splitToList(pricing.getStyleColors()));
            vo.setStyleSizes(splitToList(pricing.getStyleSizes()));
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(DevProjectSaveReq req) {
        String tenantId = AuthContext.tenantId();
        String projectNo = StrUtil.isBlank(req.getProjectNo())
                ? nextProjectNo(tenantId) : req.getProjectNo().trim();
        ensureProjectNoAvailable(tenantId, projectNo, null);

        DevProductDevelopment project = new DevProductDevelopment();
        project.setTenantId(tenantId);
        project.setProjectNo(projectNo);
        fill(project, req);
        project.setReferenceImages(toJson(req.getReferenceImages()));
        project.setIsPattern(0);
        project.setIsSyncedKd(0);
        project.setReviewStatus(DevProductDevelopment.REVIEW_DRAFT);
        project.setCreatedBy(currentUserName());
        project.setCreatedTime(LocalDateTime.now());
        project.setUpdatedTime(LocalDateTime.now());
        projectMapper.insert(project);
        return project.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, DevProjectSaveReq req) {
        DevProductDevelopment project = require(id);
        if (StrUtil.isNotBlank(req.getProjectNo()) && !req.getProjectNo().trim().equals(project.getProjectNo())) {
            String newNo = req.getProjectNo().trim();
            ensureProjectNoAvailable(project.getTenantId(), newNo, id);
            project.setProjectNo(newNo);
        }
        fill(project, req);
        project.setReferenceImages(toJson(req.getReferenceImages()));
        project.setUpdatedBy(currentUserName());
        project.setUpdatedTime(LocalDateTime.now());
        projectMapper.updateById(project);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        require(id);
        // 主表软删除（全局 logic-delete-field）；制版、审版、核价子表保留作为历史留痕
        projectMapper.deleteById(id);
    }

    @Override
    public List<String> listWaves() {
        return projectMapper.selectList(Wrappers.<DevProductDevelopment>lambdaQuery()
                        .select(DevProductDevelopment::getDevelopWave)
                        .eq(DevProductDevelopment::getTenantId, AuthContext.tenantId()))
                .stream()
                .map(DevProductDevelopment::getDevelopWave)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .sorted()
                .toList();
    }

    @Override
    public DevProductDevelopment require(Long id) {
        DevProductDevelopment project = projectMapper.selectOne(
                Wrappers.<DevProductDevelopment>lambdaQuery()
                        .eq(DevProductDevelopment::getId, id)
                        .eq(DevProductDevelopment::getTenantId, AuthContext.tenantId()));
        if (project == null) {
            throw new BizException("开发项目不存在或无权访问");
        }
        return project;
    }

    private void fill(DevProductDevelopment project, DevProjectSaveReq req) {
        project.setProjectName(req.getProjectName() == null ? "" : req.getProjectName().trim());
        project.setStyleNo(req.getStyleNo());
        project.setDevelopWave(req.getDevelopWave());
        project.setLaunchTime(req.getLaunchTime());
        project.setDesignLeaderId(req.getDesignLeaderId());
        project.setDesignLeaderName(req.getDesignLeaderName());
        project.setProjectMembers(req.getProjectMembers());
        project.setPatternMakerId(req.getPatternMakerId());
        project.setPatternMakerName(req.getPatternMakerName());
        project.setBrandPosition(StrUtil.blankToDefault(req.getBrandPosition(), DevConstants.BRAND_POSITION_MASS));
        project.setStyleTheme(req.getStyleTheme());
        project.setTargetCustomerTags(req.getTargetCustomerTags());
        project.setPlanFileUrl(req.getPlanFileUrl());
        project.setTrendReportUrl(req.getTrendReportUrl());
        project.setRemark(req.getRemark());
    }

    private void ensureProjectNoAvailable(String tenantId, String projectNo, Long excludeId) {
        Long count = projectMapper.selectCount(Wrappers.<DevProductDevelopment>lambdaQuery()
                .eq(DevProductDevelopment::getTenantId, tenantId)
                .eq(DevProductDevelopment::getProjectNo, projectNo)
                .ne(excludeId != null, DevProductDevelopment::getId, excludeId));
        if (count != null && count > 0) {
            throw new BizException("项目编号已存在: " + projectNo);
        }
    }

    /** 编号规则：PRJ + yyyyMM + 3 位序号，如 PRJ202611001 */
    private String nextProjectNo(String tenantId) {
        String prefix = DevConstants.PROJECT_NO_PREFIX + LocalDateTime.now().format(MONTH_FORMAT);
        DevProductDevelopment latest = projectMapper.selectOne(
                Wrappers.<DevProductDevelopment>lambdaQuery()
                        .eq(DevProductDevelopment::getTenantId, tenantId)
                        .likeRight(DevProductDevelopment::getProjectNo, prefix)
                        .orderByDesc(DevProductDevelopment::getProjectNo)
                        .last("LIMIT 1"));
        int next = 1;
        if (latest != null && latest.getProjectNo() != null && latest.getProjectNo().length() > prefix.length()) {
            String tail = latest.getProjectNo().substring(prefix.length());
            if (StrUtil.isNumeric(tail)) {
                next = Integer.parseInt(tail) + 1;
            }
        }
        return prefix + String.format("%03d", next);
    }

    private String currentUserName() {
        LoginUser user = AuthContext.get();
        if (user == null) {
            return "";
        }
        return StrUtil.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername();
    }

    static <T> List<T> parseList(String json, Class<T> clazz) {
        if (StrUtil.isBlank(json)) {
            return List.of();
        }
        try {
            return JSON.parseArray(json, clazz);
        } catch (Exception e) {
            return List.of();
        }
    }

    static List<String> splitToList(String value) {
        if (StrUtil.isBlank(value)) {
            return List.of();
        }
        return java.util.Arrays.stream(value.split(","))
                .map(String::trim).filter(StrUtil::isNotBlank).distinct().toList();
    }

    static String toJson(Object value) {
        return value == null ? null : JSON.toJSONString(value);
    }
}
