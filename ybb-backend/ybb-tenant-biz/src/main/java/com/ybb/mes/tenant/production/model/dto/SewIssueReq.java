package com.ybb.mes.tenant.production.model.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 发扎参数：批量把待发扎的扎包指定给班组
 */
@Data
public class SewIssueReq {

    /** 扎包ID列表 */
    @NotEmpty(message = "请选择要发扎的扎包")
    private List<Long> bundleIds;

    /** 接收班组ID */
    private Long teamId;

    /** 接收班组名称（冗余快照） */
    private String teamName;

    private String remark;
}
