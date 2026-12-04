package com.ybb.mes.tenant.outsource.model.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 委外单新增 / 编辑请求（单头信息 + 扎包明细ID）。
 */
@Data
public class OutsourceCreateDTO {

    /** 扎包明细（至少一扎） */
    @NotEmpty(message = "至少选择一扎")
    private List<Long> bundleIds;

    /** 外协工厂 */
    @NotNull(message = "请选择外协工厂")
    private Long factoryId;

    /** 委外类型：SEWING/PRINTING/EMBROIDERY/WASHING/PLEATING/BEADING/OTHER */
    private String outsourceType;

    /** 外协加工工序/工艺 */
    private String processName;

    /** 工艺要求/加工说明 */
    private String processRequire;

    /** 工厂联系人（留空取工厂档案） */
    private String contactPerson;

    /** 联系电话（留空取工厂档案） */
    private String contactPhone;

    /** 优先级：NORMAL / URGENT */
    private String priority;

    /** 预计回厂日期 */
    private LocalDate expectReturnTime;

    private String remark;
}
