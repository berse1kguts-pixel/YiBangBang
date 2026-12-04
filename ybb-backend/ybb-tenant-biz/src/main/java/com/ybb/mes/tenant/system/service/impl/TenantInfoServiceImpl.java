package com.ybb.mes.tenant.system.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.system.entity.SysTenant;
import com.ybb.mes.common.system.mapper.SysTenantMapper;
import com.ybb.mes.tenant.system.model.dto.TenantInfoReq;
import com.ybb.mes.tenant.system.model.vo.TenantInfoVO;
import com.ybb.mes.tenant.system.service.TenantInfoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TenantInfoServiceImpl implements TenantInfoService {

    private final SysTenantMapper tenantMapper;

    @Override
    public TenantInfoVO get() {
        SysTenant tenant = requireTenant();
        TenantInfoVO vo = new TenantInfoVO();
        vo.setTenantId(tenant.getTenantId());
        vo.setTenantName(tenant.getTenantName());
        vo.setLogo(tenant.getLogo());
        vo.setContactName(tenant.getContactName());
        vo.setContactPhone(tenant.getContactPhone());
        vo.setEmail(tenant.getEmail());
        vo.setAddress(tenant.getAddress());
        vo.setIntro(tenant.getIntro());
        return vo;
    }

    @Override
    public void update(TenantInfoReq req) {
        LoginUser current = AuthContext.require();
        if (!current.isAdmin()) {
            throw new BizException("仅企业超管可维护企业信息");
        }
        SysTenant tenant = requireTenant();
        tenant.setLogo(StrUtil.emptyToNull(req.getLogo()));
        tenant.setContactName(req.getContactName());
        tenant.setContactPhone(req.getContactPhone());
        tenant.setEmail(req.getEmail());
        tenant.setAddress(req.getAddress());
        tenant.setIntro(req.getIntro());
        tenantMapper.updateById(tenant);
    }

    private SysTenant requireTenant() {
        SysTenant tenant = tenantMapper.selectOne(Wrappers.<SysTenant>lambdaQuery()
                .eq(SysTenant::getTenantId, AuthContext.tenantId()));
        if (tenant == null) {
            throw new BizException("租户不存在");
        }
        return tenant;
    }
}
