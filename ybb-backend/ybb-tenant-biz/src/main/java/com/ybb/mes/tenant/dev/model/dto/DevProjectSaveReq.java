package com.ybb.mes.tenant.dev.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * 产品开发项目立项 / 编辑入参
 */
@Data
public class DevProjectSaveReq {

    /** 项目编号；留空时由后端按 PRJ + 年月 + 序号自动生成 */
    private String projectNo;

    @NotBlank(message = "项目名称不能为空")
    private String projectName;

    private String styleNo;

    private String developWave;

    /** YYYY-MM-DD */
    private String launchTime;

    private String designLeaderId;

    private String designLeaderName;

    private String projectMembers;

    private String patternMakerId;

    private String patternMakerName;

    /** LUXURY / MID_HIGH / MID / MASS */
    private String brandPosition;

    private String styleTheme;

    private String targetCustomerTags;

    private String planFileUrl;

    private String trendReportUrl;

    /** 参考款式图 URL 列表 */
    private List<String> referenceImages;

    private String remark;
}
