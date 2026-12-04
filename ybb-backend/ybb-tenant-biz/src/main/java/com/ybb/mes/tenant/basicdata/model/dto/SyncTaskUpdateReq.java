package com.ybb.mes.tenant.basicdata.model.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 同步任务配置修改请求
 */
@Data
public class SyncTaskUpdateReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 每日执行时间 HH:mm */
    private String scheduleTime;

    /** FULL-全量 / INCREMENTAL-增量 */
    private String syncMode;

    /** 1-启用 0-停用 */
    private Integer enabled;

    /** 启动时执行：1-是 0-否 */
    private Integer runOnStartup;
}
