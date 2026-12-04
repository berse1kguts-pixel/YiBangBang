package com.ybb.mes.tenant.production.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 生产排产单保存参数
 */
@Data
public class ScheduleSaveReq {

    /** 关联生产任务单（编辑时可不传） */
    private Long taskId;

    @NotNull(message = "请选择计划开工日期")
    private LocalDate planStartDate;

    @NotNull(message = "请选择计划完工日期")
    private LocalDate planEndDate;

    private LocalDate deliveryDate;

    private String remark;

    @Valid
    @NotEmpty(message = "请至少选择一行排产明细")
    private List<ScheduleItemSaveReq> items;
}
