package com.ybb.mes.admin.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class MenuSaveReq {

    private Long parentId;

    @NotBlank(message = "请输入菜单名称")
    @Size(max = 50, message = "菜单名称不能超过 50 个字符")
    private String menuName;

    @NotBlank(message = "请输入菜单编码")
    @Size(max = 64, message = "菜单编码不能超过 64 个字符")
    private String menuCode;

    @NotBlank(message = "请选择菜单类型")
    private String menuType;

    private String routePath;

    private String icon;

    private Integer sortNo;

    private Integer visible;

    @NotNull(message = "请选择状态")
    private Integer status;

    private String remark;
}
