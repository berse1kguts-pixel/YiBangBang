package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

/**
 * 班组可选员工
 */
@Data
public class ProductionTeamEmployeeVO {

    private Long id;

    private String username;

    private String realName;

    private String deptName;

    private String phone;
}
