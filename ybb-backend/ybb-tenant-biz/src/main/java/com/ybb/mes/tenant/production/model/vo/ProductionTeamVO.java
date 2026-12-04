package com.ybb.mes.tenant.production.model.vo;

import com.ybb.mes.tenant.production.model.entity.ProductionTeamMember;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ProductionTeamVO {

    private Long id;

    private String teamCode;

    private String teamName;

    private String workshop;

    /** 班组职责编码列表 */
    private List<String> processCodes;

    private Long leaderId;

    private String leaderName;

    private String status;

    private String remark;

    private Integer memberCount;

    private LocalDateTime createdTime;

    /** 班组成员，仅详情返回 */
    private List<ProductionTeamMember> members;
}
