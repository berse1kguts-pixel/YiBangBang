package com.ybb.mes.tenant.equipment.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.constant.EquipmentConstants;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.tenant.equipment.mapper.EquipmentInspectionMapper;
import com.ybb.mes.tenant.equipment.mapper.EquipmentMapper;
import com.ybb.mes.tenant.equipment.model.dto.EquipmentSaveReq;
import com.ybb.mes.tenant.equipment.model.entity.Equipment;
import com.ybb.mes.tenant.equipment.model.entity.EquipmentInspection;
import com.ybb.mes.tenant.equipment.service.EquipmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EquipmentServiceImpl implements EquipmentService {

    private final EquipmentMapper equipmentMapper;
    private final EquipmentInspectionMapper inspectionMapper;

    @Override
    public PageResult<Equipment> page(long current, long size, String keyword, String eqType, String status) {
        String tenantId = AuthContext.tenantId();
        IPage<Equipment> page = equipmentMapper.selectPage(new Page<>(current, size),
                Wrappers.<Equipment>lambdaQuery()
                        .eq(Equipment::getTenantId, tenantId)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(Equipment::getEqCode, keyword)
                                .or().like(Equipment::getEqName, keyword))
                        .eq(StrUtil.isNotBlank(eqType), Equipment::getEqType, eqType)
                        .eq(StrUtil.isNotBlank(status), Equipment::getStatus, status)
                        .orderByDesc(Equipment::getId));
        return PageResult.of(page);
    }

    @Override
    public List<Equipment> options() {
        return equipmentMapper.selectList(Wrappers.<Equipment>lambdaQuery()
                .eq(Equipment::getTenantId, AuthContext.tenantId())
                .ne(Equipment::getStatus, EquipmentConstants.STATUS_SCRAP)
                .orderByAsc(Equipment::getEqCode));
    }

    @Override
    public void create(EquipmentSaveReq req) {
        String tenantId = AuthContext.tenantId();
        validateCode(tenantId, req.getEqCode(), null);

        Equipment equipment = new Equipment();
        equipment.setTenantId(tenantId);
        apply(equipment, req);
        equipmentMapper.insert(equipment);
    }

    @Override
    public void update(Long id, EquipmentSaveReq req) {
        String tenantId = AuthContext.tenantId();
        Equipment equipment = requireEquipment(tenantId, id);
        validateCode(tenantId, req.getEqCode(), id);

        apply(equipment, req);
        equipmentMapper.updateById(equipment);
    }

    @Override
    public void delete(Long id) {
        String tenantId = AuthContext.tenantId();
        requireEquipment(tenantId, id);

        Long count = inspectionMapper.selectCount(Wrappers.<EquipmentInspection>lambdaQuery()
                .eq(EquipmentInspection::getTenantId, tenantId)
                .eq(EquipmentInspection::getEquipmentId, id));
        if (count != null && count > 0) {
            throw new BizException("该设备存在巡检记录，无法删除");
        }
        equipmentMapper.deleteById(id);
    }

    private void apply(Equipment equipment, EquipmentSaveReq req) {
        equipment.setEqCode(req.getEqCode().trim());
        equipment.setEqName(req.getEqName().trim());
        equipment.setEqType(StrUtil.blankToDefault(req.getEqType(), EquipmentConstants.DEFAULT_TYPE));
        equipment.setModel(StrUtil.emptyToNull(req.getModel()));
        equipment.setBrand(StrUtil.emptyToNull(req.getBrand()));
        equipment.setWorkshop(StrUtil.emptyToNull(req.getWorkshop()));
        equipment.setLocation(StrUtil.emptyToNull(req.getLocation()));
        equipment.setKeeper(StrUtil.emptyToNull(req.getKeeper()));
        equipment.setSupplier(StrUtil.emptyToNull(req.getSupplier()));
        equipment.setPurchaseDate(req.getPurchaseDate());
        equipment.setEnabledDate(req.getEnabledDate());
        equipment.setStatus(StrUtil.blankToDefault(req.getStatus(), EquipmentConstants.STATUS_NORMAL));
        equipment.setRemark(StrUtil.emptyToNull(req.getRemark()));
    }

    private Equipment requireEquipment(String tenantId, Long id) {
        Equipment equipment = equipmentMapper.selectById(id);
        if (equipment == null || !tenantId.equals(equipment.getTenantId())) {
            throw new BizException("设备不存在");
        }
        return equipment;
    }

    private void validateCode(String tenantId, String eqCode, Long selfId) {
        Long count = equipmentMapper.selectCount(Wrappers.<Equipment>lambdaQuery()
                .eq(Equipment::getTenantId, tenantId)
                .eq(Equipment::getEqCode, eqCode.trim())
                .ne(selfId != null, Equipment::getId, selfId));
        if (count != null && count > 0) {
            throw new BizException("设备编码已存在");
        }
    }
}
