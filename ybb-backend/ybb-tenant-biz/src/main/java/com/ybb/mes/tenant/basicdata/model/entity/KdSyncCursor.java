package com.ybb.mes.tenant.basicdata.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 金蝶增量同步游标实体 (kd_sync_cursor)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("kd_sync_cursor")
public class KdSyncCursor implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 同步对象类型: MATERIAL, UNIT, STORE, BOM, MO_TASK */
    private String syncType;

    /** 上次同步的最大修改时间游标 */
    private LocalDateTime lastModifyTime;

    /** 上次执行同步时间 */
    private LocalDateTime lastSyncTime;

    /** 状态: IDLE, RUNNING, FAILED */
    private String status;

    /** 最近一次异常信息 */
    private String errorMsg;
}
