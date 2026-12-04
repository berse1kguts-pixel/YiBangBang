package com.ybb.mes.tenant.production.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class ProductionTeamSaveReq {

    @NotBlank(message = "请输入班组编码")
    @Size(max = 50, message = "班组编码不能超过 50 个字符")
    private String teamCode;

    @NotBlank(message = "请输入班组名称")
    @Size(max = 100, message = "班组名称不能超过 100 个字符")
    private String teamName;

    private String workshop;

    @NotEmpty(message = "请选择班组职责")
    private List<String> processCodes;

    @NotNull(message = "请选择班组长")
    private Long leaderId;

    @NotEmpty(message = "请选择班组成员")
    private List<Long> memberIds;

    private String status;

    private String remark;
}
