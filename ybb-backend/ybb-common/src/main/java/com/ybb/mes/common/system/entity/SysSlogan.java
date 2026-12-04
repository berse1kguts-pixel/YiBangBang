package com.ybb.mes.common.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 工位端暖心提示语（平台级全局配置，所有租户共用；退出/交接班小结问候语）
 */
@Data
@TableName("sys_slogan")
public class SysSlogan implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    /** 固定 default（平台级全局，所有租户共用） */
    private String tenantId;

    /** 场景: WORKER_EXIT-工人退出, QC_EXIT-质检退出 */
    private String scene;

    private String content;

    /** 状态: 1-启用, 0-停用 */
    private Integer status;

    private Integer sortNo;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
