package com.ybb.mes.admin.model.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PlatformUserVO {

    private Long id;

    private String username;

    private String realName;

    private String phone;

    private Integer status;

    private Integer isSuper;

    private LocalDateTime createdTime;
}
