package com.ybb.mes.tenant.equipment.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.constant.EquipmentConstants;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.equipment.mapper.EquipmentInspectionMapper;
import com.ybb.mes.tenant.equipment.mapper.EquipmentMapper;
import com.ybb.mes.tenant.equipment.model.dto.EquipmentInspectionHandleReq;
import com.ybb.mes.tenant.equipment.model.dto.EquipmentInspectionSaveReq;
import com.ybb.mes.tenant.equipment.model.entity.Equipment;
import com.ybb.mes.tenant.equipment.model.entity.EquipmentInspection;
import com.ybb.mes.tenant.equipment.service.EquipmentInspectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class EquipmentInspectionServiceImpl implements EquipmentInspectionService {

    private static final Set<String> INSPECT_TYPES = Set.of(
            EquipmentConstants.INSPECT_DAILY, EquipmentConstants.INSPECT_WEEKLY,
            EquipmentConstants.INSPECT_MONTHLY, EquipmentConstants.INSPECT_SPECIAL);
    private static final Set<String> RESULTS = Set.of(EquipmentConstants.RESULT_NORMAL, EquipmentConstants.RESULT_ABNORMAL);
    private static final String RESULT_ABNORMAL = EquipmentConstants.RESULT_ABNORMAL;
    private static final String HANDLE_PENDING = EquipmentConstants.HANDLE_PENDING;
    private static final String HANDLE_DONE = EquipmentConstants.HANDLE_DONE;

    private final EquipmentInspectionMapper inspectionMapper;
    private final EquipmentMapper equipmentMapper;

    @Override
    public PageResult<EquipmentInspection> page(long current, long size, String keyword, String result,
                                                String handleStatus) {
        String tenantId = AuthContext.tenantId();
        IPage<EquipmentInspection> page = inspectionMapper.selectPage(new Page<>(current, size),
                Wrappers.<EquipmentInspection>lambdaQuery()
                        .eq(EquipmentInspection::getTenantId, tenantId)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(EquipmentInspection::getInspectionNo, keyword)
                                .or().like(EquipmentInspection::getEqCode, keyword)
                                .or().like(EquipmentInspection::getEqName, keyword)
                                .or().like(EquipmentInspection::getInspector, keyword))
                        .eq(StrUtil.isNotBlank(result), EquipmentInspection::getResult, result)
                        .eq(StrUtil.isNotBlank(handleStatus), EquipmentInspection::getHandleStatus, handleStatus)
                        .orderByDesc(EquipmentInspection::getInspectTime)
                        .orderByDesc(EquipmentInspection::getId));
        return PageResult.of(page);
    }

    @Override
    public void create(EquipmentInspectionSaveReq req) {
        String tenantId = AuthContext.tenantId();
        validateType(req.getInspectType());
        validateResult(req.getResult());
        if (RESULT_ABNORMAL.equals(req.getResult()) && StrUtil.isBlank(req.getProblemDesc())) {
            throw new BizException("请填写异常描述");
        }

        Equipment equipment = equipmentMapper.selectById(req.getEquipmentId());
        if (equipment == null || !tenantId.equals(equipment.getTenantId())) {
            throw new BizException("设备不存在");
        }

        EquipmentInspection record = new EquipmentInspection();
        record.setTenantId(tenantId);
        record.setInspectionNo(nextInspectionNo(tenantId));
        record.setEquipmentId(equipment.getId());
        record.setEqCode(equipment.getEqCode());
        record.setEqName(equipment.getEqName());
        record.setInspectType(req.getInspectType());
        record.setInspector(req.getInspector().trim());
        record.setInspectTime(req.getInspectTime());
        record.setResult(req.getResult());
        record.setProblemDesc(StrUtil.emptyToNull(req.getProblemDesc()));
        record.setHandleStatus(RESULT_ABNORMAL.equals(req.getResult()) ? HANDLE_PENDING : null);
        record.setRemark(StrUtil.emptyToNull(req.getRemark()));
        inspectionMapper.insert(record);
    }

    @Override
    public void handle(Long id, EquipmentInspectionHandleReq req) {
        String tenantId = AuthContext.tenantId();
        EquipmentInspection record = requireInspection(tenantId, id);
        if (!RESULT_ABNORMAL.equals(record.getResult())) {
            throw new BizException("正常巡检记录无需处理");
        }
        if (HANDLE_DONE.equals(record.getHandleStatus())) {
            throw new BizException("该异常已处理");
        }

        record.setHandleStatus(HANDLE_DONE);
        record.setHandler(req.getHandler().trim());
        record.setHandleTime(LocalDateTime.now());
        record.setHandleRemark(StrUtil.emptyToNull(req.getHandleRemark()));
        inspectionMapper.updateById(record);
    }

    @Override
    public void delete(Long id) {
        String tenantId = AuthContext.tenantId();
        requireInspection(tenantId, id);
        inspectionMapper.deleteById(id);
    }

    private EquipmentInspection requireInspection(String tenantId, Long id) {
        EquipmentInspection record = inspectionMapper.selectById(id);
        if (record == null || !tenantId.equals(record.getTenantId())) {
            throw new BizException("巡检记录不存在");
        }
        return record;
    }

    private void validateType(String type) {
        if (!INSPECT_TYPES.contains(type)) {
            throw new BizException("巡检类型不正确");
        }
    }

    private void validateResult(String result) {
        if (!RESULTS.contains(result)) {
            throw new BizException("巡检结果不正确");
        }
    }

    /** 巡检单号：XJ + yyyyMMdd + 当日最大序号 +1 */
    private String nextInspectionNo(String tenantId) {
        String prefix = "XJ" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        EquipmentInspection last = inspectionMapper.selectOne(Wrappers.<EquipmentInspection>lambdaQuery()
                .eq(EquipmentInspection::getTenantId, tenantId)
                .likeRight(EquipmentInspection::getInspectionNo, prefix)
                .orderByDesc(EquipmentInspection::getInspectionNo)
                .last("LIMIT 1"));
        int seq = 1;
        if (last != null && last.getInspectionNo().length() > prefix.length()) {
            try {
                seq = Integer.parseInt(last.getInspectionNo().substring(prefix.length())) + 1;
            } catch (NumberFormatException ignored) {
                seq = 1;
            }
        }
        return prefix + String.format("%03d", seq);
    }
}
