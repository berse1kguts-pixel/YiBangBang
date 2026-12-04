package com.ybb.mes.tenant.productionline.model.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProductionLineSaveReq {

    @NotBlank(message = "请输入产线编码")
    @Size(max = 50, message = "产线编码不能超过 50 个字符")
    private String lineCode;

    @NotBlank(message = "请输入产线名称")
    @Size(max = 100, message = "产线名称不能超过 100 个字符")
    private String lineName;

    @NotBlank(message = "请选择吊挂品牌")
    private String hangerBrand;

    @Size(max = 64, message = "所属车间不能超过 64 个字符")
    private String workshop;

    @Size(max = 50, message = "负责人不能超过 50 个字符")
    private String lineLeader;

    @Size(max = 16, message = "通信协议不能超过 16 个字符")
    private String protocol;

    @Size(max = 64, message = "服务器地址不能超过 64 个字符")
    private String ipAddress;

    @Min(value = 1, message = "端口必须在 1-65535 之间")
    @Max(value = 65535, message = "端口必须在 1-65535 之间")
    private Integer port;

    private String status;

    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;
}
