package com.ybb.mes.tenant.quality.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 质检项保存请求 DTO
 */
@Data
public class QcItemSaveReq {

    /** 质检项编码（可选，若不传系统自动按工段前缀生成） */
    private String itemCode;

    @NotBlank(message = "质检项名称不能为空")
    private String itemName;

    @NotBlank(message = "所属工段大类不能为空")
    private String category;

    @NotBlank(message = "检验方式不能为空")
    private String checkMethod;

    private String standardDesc;

    private String defectGrade;

    private Integer sortNo;

    private Integer status;

    private String remark;
}
