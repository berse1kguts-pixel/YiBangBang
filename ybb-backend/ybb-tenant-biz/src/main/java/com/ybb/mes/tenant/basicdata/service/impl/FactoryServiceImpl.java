package com.ybb.mes.tenant.basicdata.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.routing.entity.MdProcess;
import com.ybb.mes.tenant.basicdata.mapper.FactoryMapper;
import com.ybb.mes.tenant.basicdata.model.dto.FactorySaveDTO;
import com.ybb.mes.tenant.basicdata.model.entity.Factory;
import com.ybb.mes.tenant.basicdata.service.FactoryService;
import com.ybb.mes.tenant.basicdata.service.ProcessConfigService;
import com.ybb.mes.tenant.system.service.CodeSequenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FactoryServiceImpl implements FactoryService {

    private final FactoryMapper factoryMapper;
    private final CodeSequenceService codeSequenceService;
    private final ProcessConfigService processConfigService;

    @Override
    public PageResult<Factory> page(long page, long size, String keyword, String status) {
        String tenantId = AuthContext.tenantId();
        IPage<Factory> p = factoryMapper.selectPage(new Page<>(Math.max(page, 1), Math.max(size, 1)),
                Wrappers.<Factory>lambdaQuery()
                        .eq(Factory::getTenantId, tenantId)
                        .eq(Factory::getIsDeleted, 0)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(Factory::getFactoryCode, keyword)
                                .or().like(Factory::getFactoryName, keyword)
                                .or().like(Factory::getContactPerson, keyword))
                        .eq(StrUtil.isNotBlank(status), Factory::getStatus, status)
                        .orderByAsc(Factory::getFactoryCode)
                        .orderByDesc(Factory::getId));
        return PageResult.of(p);
    }

    @Override
    public List<Factory> options() {
        String tenantId = AuthContext.tenantId();
        return factoryMapper.selectList(Wrappers.<Factory>lambdaQuery()
                .eq(Factory::getTenantId, tenantId)
                .eq(Factory::getIsDeleted, 0)
                .eq(Factory::getStatus, "ENABLED")
                .orderByAsc(Factory::getFactoryCode));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(FactorySaveDTO dto) {
        String tenantId = AuthContext.tenantId();
        String code = StrUtil.blankToDefault(dto.getFactoryCode(),
                codeSequenceService.nextCode(tenantId, "FACTORY", "FAC"));
        requireCodeUnique(tenantId, code, null);

        Factory factory = new Factory();
        applyFields(factory, dto);
        factory.setTenantId(tenantId);
        factory.setFactoryCode(code);
        factory.setIsDeleted(0);
        factory.setCreatedBy(currentUserName());
        factoryMapper.insert(factory);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, FactorySaveDTO dto) {
        String tenantId = AuthContext.tenantId();
        Factory factory = requireFactory(tenantId, id);
        if (StrUtil.isNotBlank(dto.getFactoryCode()) && !dto.getFactoryCode().equals(factory.getFactoryCode())) {
            requireCodeUnique(tenantId, dto.getFactoryCode(), id);
            factory.setFactoryCode(dto.getFactoryCode());
        }
        applyFields(factory, dto);
        factory.setUpdatedBy(currentUserName());
        factoryMapper.updateById(factory);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleStatus(Long id, String status) {
        String tenantId = AuthContext.tenantId();
        Factory factory = requireFactory(tenantId, id);
        factory.setStatus("DISABLED".equals(status) ? "DISABLED" : "ENABLED");
        factory.setUpdatedBy(currentUserName());
        factoryMapper.updateById(factory);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        String tenantId = AuthContext.tenantId();
        requireFactory(tenantId, id);
        factoryMapper.delete(Wrappers.<Factory>lambdaQuery()
                .eq(Factory::getTenantId, tenantId)
                .eq(Factory::getId, id));
    }

    private Factory requireFactory(String tenantId, Long id) {
        if (id == null) {
            throw new BizException("工厂ID不能为空");
        }
        Factory factory = factoryMapper.selectOne(Wrappers.<Factory>lambdaQuery()
                .eq(Factory::getId, id)
                .eq(Factory::getTenantId, tenantId)
                .eq(Factory::getIsDeleted, 0));
        if (factory == null) {
            throw new BizException("工厂档案不存在或已被删除");
        }
        return factory;
    }

    private void requireCodeUnique(String tenantId, String code, Long excludeId) {
        Long count = factoryMapper.selectCount(Wrappers.<Factory>lambdaQuery()
                .eq(Factory::getTenantId, tenantId)
                .eq(Factory::getFactoryCode, code)
                .eq(Factory::getIsDeleted, 0)
                .ne(excludeId != null, Factory::getId, excludeId));
        if (count != null && count > 0) {
            throw new BizException("工厂编码已存在: " + code);
        }
    }

    private void applyFields(Factory factory, FactorySaveDTO dto) {
        factory.setFactoryName(dto.getFactoryName());
        factory.setContactPerson(dto.getContactPerson());
        factory.setContactPhone(dto.getContactPhone());
        factory.setAddress(dto.getAddress());
        factory.setSettleType(StrUtil.blankToDefault(dto.getSettleType(), "PIECE"));
        factory.setStatus(StrUtil.blankToDefault(dto.getStatus(), "ENABLED"));
        factory.setRemark(dto.getRemark());

        List<Long> caps = dto.getProcessCaps();
        if (caps == null || caps.isEmpty()) {
            factory.setProcessCaps(null);
            factory.setProcessCapsName(null);
            return;
        }
        factory.setProcessCaps(caps.stream().map(String::valueOf).collect(Collectors.joining(",")));
        List<MdProcess> processes = processConfigService.getProcesses(AuthContext.tenantId(), null, true);
        Map<Long, MdProcess> byId = processes.stream()
                .collect(Collectors.toMap(MdProcess::getId, Function.identity(), (a, b) -> a));
        String names = caps.stream()
                .map(id -> byId.get(id) == null ? null : byId.get(id).getProcessName())
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.joining("、"));
        factory.setProcessCapsName(names);
    }

    private String currentUserName() {
        LoginUser user = AuthContext.get();
        if (user == null) {
            return "";
        }
        return StrUtil.isNotBlank(user.getRealName()) ? user.getRealName() : user.getUsername();
    }
}
