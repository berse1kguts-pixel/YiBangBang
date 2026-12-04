package com.ybb.mes.tenant.outsource.model.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 委外回收单质检判定请求（按回收明细逐扎判定）。
 */
@Data
public class OutsourceInspectDTO {

    @NotEmpty(message = "请提交质检明细")
    private List<Item> items;

    @Data
    public static class Item {

        /** 回收明细ID */
        @NotNull(message = "回收明细ID不能为空")
        private Long returnItemId;

        /** PASS / REWORK / SCRAP */
        private String inspectResult;

        private Integer defectQty;

        private String inspectorName;

        private String disposition;

        private String remark;
    }
}
