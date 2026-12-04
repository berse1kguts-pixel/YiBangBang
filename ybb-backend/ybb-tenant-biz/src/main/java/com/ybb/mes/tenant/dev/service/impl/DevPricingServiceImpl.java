package com.ybb.mes.tenant.dev.service.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.constant.DevConstants;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.tenant.dev.mapper.DevFirmPricingMapper;
import com.ybb.mes.tenant.dev.model.dto.DevPricingSaveReq;
import com.ybb.mes.tenant.dev.model.entity.DevFirmPricing;
import com.ybb.mes.tenant.dev.model.entity.DevProductDevelopment;
import com.ybb.mes.tenant.dev.model.vo.DevPricingDetailVO;
import com.ybb.mes.tenant.dev.service.DevPricingService;
import com.ybb.mes.tenant.dev.service.DevProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DevPricingServiceImpl implements DevPricingService {

    private final DevFirmPricingMapper pricingMapper;
    private final DevProjectService projectService;

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    @Override
    public DevPricingDetailVO get(Long projectId) {
        DevProductDevelopment project = projectService.require(projectId);
        DevFirmPricing pricing = find(projectId);
        DevPricingDetailVO vo = base(project, pricing);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DevPricingDetailVO save(DevPricingSaveReq req) {
        if (req.getProjectId() == null) {
            throw new BizException("projectId 不能为空");
        }
        DevProductDevelopment project = projectService.require(req.getProjectId());
        String tenantId = AuthContext.tenantId();
        LocalDateTime now = LocalDateTime.now();

        // 逐行计算小计，成本汇总以后端计算为准，不采信前端汇总
        BigDecimal fabricCost = calcBom(req.getFabricBom());
        BigDecimal accessoryCost = calcBom(req.getAccessoryBom());
        BigDecimal processingFee = nvl(req.getProcessingFee());
        BigDecimal patternFee = nvl(req.getPatternFee());
        BigDecimal logisticsFee = nvl(req.getLogisticsFee());
        BigDecimal otherFee = nvl(req.getOtherFee());
        BigDecimal unitBasePrice = fabricCost.add(accessoryCost)
                .add(processingFee).add(patternFee).add(logisticsFee).add(otherFee)
                .setScale(2, RoundingMode.HALF_UP);

        DevFirmPricing pricing = find(req.getProjectId());
        if (pricing == null) {
            pricing = new DevFirmPricing();
            pricing.setTenantId(tenantId);
            pricing.setProductDevelopmentId(req.getProjectId());
            pricing.setCreatedBy(currentUserName());
            pricing.setCreatedTime(now);
        }
        pricing.setFabricBomJson(toJson(req.getFabricBom()));
        pricing.setAccessoryBomJson(toJson(req.getAccessoryBom()));
        pricing.setFabricCost(fabricCost);
        pricing.setAccessoryCost(accessoryCost);
        pricing.setProcessingFee(processingFee);
        pricing.setPatternFee(patternFee);
        pricing.setLogisticsFee(logisticsFee);
        pricing.setOtherFee(otherFee);
        pricing.setUnitBasePrice(unitBasePrice);
        pricing.setSuggestSellingPrice(nvl(req.getSuggestSellingPrice()));
        pricing.setStyleColors(join(req.getStyleColors()));
        pricing.setStyleSizes(join(req.getStyleSizes()));
        pricing.setStatus(StrUtil.blankToDefault(req.getStatus(), DevConstants.PRICING_STATUS_CONFIRMED));
        pricing.setUpdatedTime(now);

        if (pricing.getId() == null) {
            pricingMapper.insert(pricing);
        } else {
            pricingMapper.updateById(pricing);
        }
        return base(project, pricing);
    }

    private DevPricingDetailVO base(DevProductDevelopment project, DevFirmPricing pricing) {
        DevPricingDetailVO vo = new DevPricingDetailVO();
        vo.setProjectId(project.getId());
        vo.setProjectNo(project.getProjectNo());
        vo.setProjectName(project.getProjectName());
        vo.setStyleNo(project.getStyleNo());
        vo.setReviewStatus(project.getReviewStatus());
        vo.setPricing(pricing);
        if (pricing != null) {
            vo.setFabricBom(parseBom(pricing.getFabricBomJson()));
            vo.setAccessoryBom(parseBom(pricing.getAccessoryBomJson()));
            vo.setStyleColors(DevProjectServiceImpl.splitToList(pricing.getStyleColors()));
            vo.setStyleSizes(DevProjectServiceImpl.splitToList(pricing.getStyleSizes()));
        }
        return vo;
    }

    private DevFirmPricing find(Long projectId) {
        return pricingMapper.selectOne(Wrappers.<DevFirmPricing>lambdaQuery()
                .eq(DevFirmPricing::getTenantId, AuthContext.tenantId())
                .eq(DevFirmPricing::getProductDevelopmentId, projectId)
                .last("LIMIT 1"));
    }

    /** 计算 BOM 明细小计并回写到 DTO，返回该项成本合计 */
    private BigDecimal calcBom(List<DevPricingSaveReq.BomItem> items) {
        if (items == null || items.isEmpty()) {
            return ZERO;
        }
        BigDecimal total = ZERO;
        for (DevPricingSaveReq.BomItem item : items) {
            BigDecimal price = nvl(item.getUnitPrice());
            BigDecimal qty = nvl(item.getUsageQty());
            BigDecimal subtotal = price.multiply(qty).setScale(2, RoundingMode.HALF_UP);
            item.setSubtotal(subtotal);
            total = total.add(subtotal);
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }

    private String toJson(Object value) {
        return value == null ? null : JSON.toJSONString(value);
    }

    private String join(List<String> values) {
        return values == null ? null : String.join(",", values);
    }

    private List<DevPricingSaveReq.BomItem> parseBom(String json) {
        return DevProjectServiceImpl.parseList(json, DevPricingSaveReq.BomItem.class);
    }

    private String currentUserName() {
        LoginUser user = AuthContext.get();
        if (user == null) {
            return "";
        }
        return StrUtil.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername();
    }
}
