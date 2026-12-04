package com.ybb.mes.tenant.system.model.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class TenantUserVO {

    private Long id;

    private String username;

    private String realName;

    private String phone;

    private String email;

    private Long deptId;

    private String deptName;

    /** 移动端工位视角：WORKER/QC/LEADER/MANAGER/BOSS */
    private String mobileView;

    private Integer isAdmin;

    private Integer status;

    private List<Long> roleIds;

    private List<String> roleNames;

    private LocalDateTime createdTime;
}
