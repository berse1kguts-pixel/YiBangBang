package com.ybb.mes.admin.model.dto;

import lombok.Data;

import java.util.List;

@Data
public class MenuAssignReq {

    private List<Long> menuIds;
}
