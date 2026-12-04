package com.ybb.mes.tenant.equipment.hanger.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 现场数采工具向 MES 云端上报的通用请求体
 */
@Data
public class HangerPushRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 租户ID */
    @NotBlank(message = "tenantId 不能为空")
    private String tenantId;

    /** 吊挂厂商代码: SRS(圣瑞斯), JACK(杰克), TGT(特高特), TESHG(特盛), OTHER(其他) */
    @NotBlank(message = "hangerBrand 不能为空")
    private String hangerBrand;

    /** 产线/线别名称，如 1号吊挂线 */
    private String lineName;

    /** 数采批次号(UUID) */
    private String batchId;

    /** 上报数据列表 */
    @NotEmpty(message = "上报记录列表 records 不能为空")
    private List<HangerPushRecordDTO> records;
}
