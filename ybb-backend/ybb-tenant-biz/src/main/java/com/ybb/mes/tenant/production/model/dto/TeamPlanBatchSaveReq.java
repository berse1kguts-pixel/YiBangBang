package com.ybb.mes.tenant.production.model.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 新建班组计划分配批次：一个班组 × 一段日期 × 多个排产明细行 × 每行每天数量
 */
@Data
public class TeamPlanBatchSaveReq {

    @NotNull(message = "请选择班组")
    private Long teamId;

    @NotNull(message = "请选择开始日期")
    private LocalDate startDate;

    @NotNull(message = "请选择结束日期")
    private LocalDate endDate;

    /** AUTO-自动平均排 MANUAL-手动排 */
    private String assignMode;

    private String remark;

    @NotEmpty(message = "请至少选择一个颜色尺码明细")
    private List<Line> lines;

    @Data
    public static class Line {

        @NotNull(message = "明细行不能为空")
        private Long scheduleItemId;

        /** key = yyyy-MM-dd，value = 当天分配件数 */
        @NotEmpty(message = "请填写至少一天的分配数量")
        private Map<String, BigDecimal> qtyByDate;
    }
}
