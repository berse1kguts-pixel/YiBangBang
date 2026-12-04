package com.ybb.mes.tenant.production.model.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 缝制扫码报工参数（一次可报多道连续工序，共用一个报工数量）
 */
@Data
public class SewReportSubmitReq {

    /** 扎号（扫码得到） */
    @NotBlank(message = "请扫描扎号")
    private String bundleNo;

    /** 工艺路线ID（扫码时带出，服务端据此取完整工序列表校验顺序） */
    @NotNull(message = "缺少工艺路线")
    private Long routingId;

    /** 选择的工艺路线工序ID（并行组须整组选，按单元连续，不能跳工序） */
    @NotEmpty(message = "请选择报工工序")
    private List<Long> routingStepIds;

    /** 本次报工数量（各工序一致，不得超过所选工序剩余数的最小值） */
    @NotNull(message = "请输入报工数量")
    @DecimalMin(value = "0.01", message = "报工数量必须大于 0")
    private BigDecimal qty;

    private String remark;

    /** 报工来源：APP 移动端, PC 电脑端, QR 扫码 */
    private String source;

    /** 代报工：实际作业员工ID（组长/主管代报时传；为空则记当前登录人） */
    private Long operatorId;

    /** 代报工：实际作业员工姓名（冗余展示用，服务端以员工档案为准） */
    private String operatorName;
}
