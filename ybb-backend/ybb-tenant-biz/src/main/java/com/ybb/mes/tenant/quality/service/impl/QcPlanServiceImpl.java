package com.ybb.mes.tenant.quality.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.constant.QcConstants;
import com.ybb.mes.common.enums.QcInspectStage;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.quality.mapper.QcPlanItemMapper;
import com.ybb.mes.tenant.quality.mapper.QcPlanMapper;
import com.ybb.mes.tenant.quality.model.dto.QcPlanSaveDTO;
import com.ybb.mes.tenant.quality.model.entity.QcPlan;
import com.ybb.mes.tenant.quality.model.entity.QcPlanItem;
import com.ybb.mes.tenant.quality.model.vo.QcPlanDetailVO;
import com.ybb.mes.tenant.system.service.CodeSequenceService;
import com.ybb.mes.tenant.quality.service.QcPlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class QcPlanServiceImpl implements QcPlanService {

    private final QcPlanMapper qcPlanMapper;
    private final QcPlanItemMapper qcPlanItemMapper;
    private final CodeSequenceService codeSequenceService;

    @Override
    public PageResult<QcPlan> page(long pageNo, long pageSize, String keyword, String planType,
                                   String inspectStage, Integer status) {
        String tenantId = AuthContext.tenantId();
        IPage<QcPlan> page = qcPlanMapper.selectPage(new Page<>(pageNo, pageSize),
                Wrappers.<QcPlan>lambdaQuery()
                        .eq(QcPlan::getTenantId, tenantId)
                        .eq(QcPlan::getIsDeleted, 0)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(QcPlan::getPlanCode, keyword)
                                .or().like(QcPlan::getPlanName, keyword))
                        .eq(StrUtil.isNotBlank(planType), QcPlan::getPlanType, planType)
                        .eq(StrUtil.isNotBlank(inspectStage), QcPlan::getInspectStage, inspectStage)
                        .eq(status != null, QcPlan::getStatus, status)
                        .orderByDesc(QcPlan::getId));
        return PageResult.of(page);
    }

    @Override
    public QcPlanDetailVO detail(Long id) {
        String tenantId = AuthContext.tenantId();
        QcPlan plan = requirePlan(tenantId, id);
        QcPlanDetailVO vo = new QcPlanDetailVO();
        BeanUtils.copyProperties(plan, vo);
        vo.setItems(loadItems(tenantId, id));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(QcPlanSaveDTO dto) {
        String tenantId = AuthContext.tenantId();
        String planCode = StrUtil.blankToDefault(dto.getPlanCode(),
                codeSequenceService.nextDateCode(tenantId, "QC_PLAN", "QCPLAN", "yyyyMMdd", 3));
        Long exists = qcPlanMapper.selectCount(Wrappers.<QcPlan>lambdaQuery()
                .eq(QcPlan::getTenantId, tenantId)
                .eq(QcPlan::getPlanCode, planCode)
                .eq(QcPlan::getIsDeleted, 0));
        if (exists > 0) {
            throw new BizException("质检方案编码已存在: " + planCode);
        }

        QcPlan plan = new QcPlan();
        applyFields(plan, dto);
        plan.setTenantId(tenantId);
        plan.setPlanCode(planCode);
        plan.setCreatedBy(currentUserName());
        plan.setIsDeleted(0);
        qcPlanMapper.insert(plan);

        saveItems(tenantId, plan.getId(), dto.getItems());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, QcPlanSaveDTO dto) {
        String tenantId = AuthContext.tenantId();
        QcPlan plan = requirePlan(tenantId, id);
        applyFields(plan, dto);
        if (StrUtil.isNotBlank(dto.getPlanCode()) && !dto.getPlanCode().equals(plan.getPlanCode())) {
            Long exists = qcPlanMapper.selectCount(Wrappers.<QcPlan>lambdaQuery()
                    .eq(QcPlan::getTenantId, tenantId)
                    .eq(QcPlan::getPlanCode, dto.getPlanCode())
                    .ne(QcPlan::getId, id)
                    .eq(QcPlan::getIsDeleted, 0));
            if (exists > 0) {
                throw new BizException("质检方案编码已被占用: " + dto.getPlanCode());
            }
            plan.setPlanCode(dto.getPlanCode());
        }
        plan.setUpdatedBy(currentUserName());
        qcPlanMapper.updateById(plan);

        // 明细整表替换：旧项逻辑删除后重新落库（调用 delete 触发 MyBatis-Plus 逻辑删除）
        qcPlanItemMapper.delete(Wrappers.<QcPlanItem>lambdaQuery()
                .eq(QcPlanItem::getTenantId, tenantId)
                .eq(QcPlanItem::getPlanId, id));
        saveItems(tenantId, id, dto.getItems());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleStatus(Long id, Integer status) {
        String tenantId = AuthContext.tenantId();
        QcPlan plan = requirePlan(tenantId, id);
        plan.setStatus(status != null && status == 1 ? 1 : 0);
        plan.setUpdatedBy(currentUserName());
        qcPlanMapper.updateById(plan);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        String tenantId = AuthContext.tenantId();
        requirePlan(tenantId, id);
        qcPlanMapper.delete(Wrappers.<QcPlan>lambdaQuery()
                .eq(QcPlan::getTenantId, tenantId)
                .eq(QcPlan::getId, id));
        qcPlanItemMapper.delete(Wrappers.<QcPlanItem>lambdaQuery()
                .eq(QcPlanItem::getTenantId, tenantId)
                .eq(QcPlanItem::getPlanId, id));
    }

    @Override
    public List<QcPlan> match(String styleNo, Long stepId, String stage) {
        String tenantId = AuthContext.tenantId();
        Map<Long, QcPlan> matched = new LinkedHashMap<>();

        // 1. 指定款号方案优先
        if (StrUtil.isNotBlank(styleNo)) {
            for (QcPlan p : qcPlanMapper.selectList(Wrappers.<QcPlan>lambdaQuery()
                    .eq(QcPlan::getTenantId, tenantId)
                    .eq(QcPlan::getIsDeleted, 0)
                    .eq(QcPlan::getStatus, 1)
                    .eq(QcPlan::getPlanType, "STYLE")
                    .eq(QcPlan::getTargetName, styleNo)
                    .orderByDesc(QcPlan::getId))) {
                matched.put(p.getId(), p);
            }
        }
        // 2. 工序专用方案
        if (stepId != null) {
            for (QcPlan p : qcPlanMapper.selectList(Wrappers.<QcPlan>lambdaQuery()
                    .eq(QcPlan::getTenantId, tenantId)
                    .eq(QcPlan::getIsDeleted, 0)
                    .eq(QcPlan::getStatus, 1)
                    .eq(QcPlan::getPlanType, "PROCESS")
                    .eq(QcPlan::getTargetId, stepId)
                    .orderByDesc(QcPlan::getId))) {
                matched.put(p.getId(), p);
            }
        }
        // 3. 品类通用方案按检验阶段兜底
        if (StrUtil.isNotBlank(stage)) {
            for (QcPlan p : qcPlanMapper.selectList(Wrappers.<QcPlan>lambdaQuery()
                    .eq(QcPlan::getTenantId, tenantId)
                    .eq(QcPlan::getIsDeleted, 0)
                    .eq(QcPlan::getStatus, 1)
                    .eq(QcPlan::getPlanType, "CATEGORY")
                    .eq(QcPlan::getInspectStage, stage)
                    .orderByDesc(QcPlan::getId))) {
                matched.put(p.getId(), p);
            }
        }
        return new ArrayList<>(matched.values());
    }

    @Override
    public List<QcPlan> options(String inspectStage) {
        String tenantId = AuthContext.tenantId();
        return qcPlanMapper.selectList(Wrappers.<QcPlan>lambdaQuery()
                .eq(QcPlan::getTenantId, tenantId)
                .eq(QcPlan::getIsDeleted, 0)
                .eq(QcPlan::getStatus, 1)
                .eq(StrUtil.isNotBlank(inspectStage), QcPlan::getInspectStage, inspectStage)
                .orderByAsc(QcPlan::getInspectStage)
                .orderByDesc(QcPlan::getId));
    }

    private QcPlan requirePlan(String tenantId, Long id) {
        if (id == null) {
            throw new BizException("质检方案ID不能为空");
        }
        QcPlan plan = qcPlanMapper.selectOne(Wrappers.<QcPlan>lambdaQuery()
                .eq(QcPlan::getId, id)
                .eq(QcPlan::getTenantId, tenantId)
                .eq(QcPlan::getIsDeleted, 0));
        if (plan == null) {
            throw new BizException("质检方案不存在或已被删除");
        }
        return plan;
    }

    private List<QcPlanItem> loadItems(String tenantId, Long planId) {
        return qcPlanItemMapper.selectList(Wrappers.<QcPlanItem>lambdaQuery()
                .eq(QcPlanItem::getTenantId, tenantId)
                .eq(QcPlanItem::getPlanId, planId)
                .eq(QcPlanItem::getIsDeleted, 0)
                .orderByAsc(QcPlanItem::getSortOrder)
                .orderByAsc(QcPlanItem::getId));
    }

    private void saveItems(String tenantId, Long planId, List<QcPlanSaveDTO.QcPlanItemDTO> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        int idx = 0;
        for (QcPlanSaveDTO.QcPlanItemDTO item : items) {
            QcPlanItem row = new QcPlanItem();
            row.setTenantId(tenantId);
            row.setPlanId(planId);
            row.setQcItemId(item.getQcItemId());
            row.setItemCode(item.getItemCode());
            row.setItemName(item.getItemName());
            row.setGrade(StrUtil.blankToDefault(item.getGrade(), "MAJOR"));
            row.setInspectMethod(StrUtil.blankToDefault(item.getInspectMethod(), "VISUAL"));
            row.setStandardDesc(item.getStandardDesc());
            row.setAllowDefectQty(item.getAllowDefectQty() != null ? item.getAllowDefectQty() : 0);
            row.setSortOrder(item.getSortOrder() != null ? item.getSortOrder() : (idx + 1) * 10);
            row.setIsDeleted(0);
            qcPlanItemMapper.insert(row);
            idx++;
        }
    }

    private void applyFields(QcPlan plan, QcPlanSaveDTO dto) {
        plan.setPlanName(dto.getPlanName());
        plan.setPlanType(StrUtil.blankToDefault(dto.getPlanType(), QcConstants.PLAN_CATEGORY));
        plan.setTargetId(dto.getTargetId());
        plan.setTargetName(dto.getTargetName());
        plan.setInspectStage(StrUtil.blankToDefault(dto.getInspectStage(), QcInspectStage.SEWING.code()));
        // 检验类型缺省按环节推定：裁片/外协=进料检，缝制=巡回检，成品=末件检
        plan.setInspectType(StrUtil.blankToDefault(dto.getInspectType(),
                defaultInspectType(plan.getInspectStage())));
        plan.setSampleType(StrUtil.blankToDefault(dto.getSampleType(), QcConstants.SAMPLE_PERCENT));
        plan.setSampleRate(dto.getSampleRate() != null ? dto.getSampleRate() : java.math.BigDecimal.valueOf(QcConstants.DEFAULT_SAMPLE_RATE));
        plan.setFixedSampleQty(dto.getFixedSampleQty() != null ? dto.getFixedSampleQty() : QcConstants.DEFAULT_FIXED_SAMPLE_QTY);
        plan.setAqlStandard(StrUtil.blankToDefault(dto.getAqlStandard(), QcConstants.DEFAULT_AQL_STANDARD));
        plan.setStatus(dto.getStatus() != null ? dto.getStatus() : QcConstants.DEFAULT_ENABLED_STATUS);
        plan.setRemark(dto.getRemark());
    }

    private String defaultInspectType(String stage) {
        if (QcInspectStage.CUT.is(stage) || QcInspectStage.SAFETY.is(stage)) return QcConstants.INSPECT_INCOMING;
        if (QcInspectStage.PACK.is(stage) || QcInspectStage.IRON.is(stage)) return QcConstants.INSPECT_FINAL;
        return QcConstants.INSPECT_PATROL;
    }

    private String currentUserName() {
        LoginUser user = AuthContext.get();
        if (user == null) {
            return "";
        }
        return StrUtil.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername();
    }
}
