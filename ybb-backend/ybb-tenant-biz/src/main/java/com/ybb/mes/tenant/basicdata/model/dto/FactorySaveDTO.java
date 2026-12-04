package com.ybb.mes.tenant.basicdata.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * 工厂档案保存请求
 */
@Data
public class FactorySaveDTO {

    /** 工厂编码，不传则由 CAS 发号服务自动颁发 */
    private String factoryCode;

    @NotBlank(message = "工厂名称不能为空")
    private String factoryName;

    private String contactPerson;

    private String contactPhone;

    private String address;

    /** 可承接工序ID列表 */
    private List<Long> processCaps;

    /** 结算方式：PIECE / PROCESS / MONTH */
    private String settleType;

    /** 状态：ENABLED / DISABLED */
    private String status;

    private String remark;
}
