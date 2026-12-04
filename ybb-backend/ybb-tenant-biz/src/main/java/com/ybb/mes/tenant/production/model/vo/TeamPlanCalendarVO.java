package com.ybb.mes.tenant.production.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 班组日历：行=班组，列=日期，单元格=当天分配件数
 */
@Data
public class TeamPlanCalendarVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 日期列表（yyyy-MM-dd） */
    private List<String> dates;

    /** 班组列表（id, name, processCodes） */
    private List<TeamRow> teams;

    /** key = teamId|date，value = 当天分配件数 */
    private Map<String, BigDecimal> cells;

    @Data
    public static class TeamRow implements Serializable {
        private Long teamId;
        private String teamCode;
        private String teamName;
        private String workshop;
        private String processCodes;
        private String leaderName;
    }
}
