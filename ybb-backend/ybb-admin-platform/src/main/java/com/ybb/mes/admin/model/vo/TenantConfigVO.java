package com.ybb.mes.admin.model.vo;

import com.ybb.mes.admin.model.dto.TenantKingdeeConfigReq;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 租户配置详情
 */
@Data
@Builder
public class TenantConfigVO {

    private String tenantId;

    private String tenantName;

    private List<Long> menuIds;

    private TenantKingdeeConfigReq kingdeeConfig;
}
