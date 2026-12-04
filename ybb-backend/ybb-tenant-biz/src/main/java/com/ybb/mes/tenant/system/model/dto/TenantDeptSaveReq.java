package com.ybb.mes.tenant.system.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TenantDeptSaveReq {

    private Long parentId;

    @NotBlank(message = "请输入部门名称")
    @Size(max = 50, message = "部门名称不能超过 50 个字符")
    private String deptName;

    private String leader;

    private String phone;

    private Integer sortNo;

    private Integer status;
}
