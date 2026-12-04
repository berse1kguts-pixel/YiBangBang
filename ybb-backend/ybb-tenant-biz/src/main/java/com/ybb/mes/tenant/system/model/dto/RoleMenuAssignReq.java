package com.ybb.mes.tenant.system.model.dto;

import lombok.Data;

import java.util.List;

@Data
public class RoleMenuAssignReq {

    private List<Long> menuIds;
}
