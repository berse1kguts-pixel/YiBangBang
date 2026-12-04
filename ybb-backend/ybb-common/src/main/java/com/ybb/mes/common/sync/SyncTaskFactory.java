package com.ybb.mes.common.sync;

import com.ybb.mes.common.sync.entity.SysSyncTask;
import com.ybb.mes.common.constant.KdSyncConstants;

import java.util.List;

/**
 * 同步任务默认注册工厂
 *
 * <p>新增同步对象时，只需在此登记默认任务，平台新建租户与存量租户初始化会统一生效。
 */
public final class SyncTaskFactory {

    private SyncTaskFactory() {
    }

    public static final String TASK_MATERIAL = "MATERIAL_SYNC";
    public static final String TASK_BOM = "BOM_SYNC";
    public static final String TASK_MO_TASK = "MO_TASK_SYNC";

    /**
     * 构建指定租户的默认任务列表
     */
    public static List<SysSyncTask> defaults(String tenantId) {
        return List.of(
                SysSyncTask.builder()
                        .tenantId(tenantId)
                        .taskCode(TASK_MATERIAL)
                        .taskName("商品档案同步")
                        .syncType("MATERIAL")
                        .description("金蝶商品档案、类别与辅助属性同步到 MES")
                        .scheduleTime("03:00")
                        .syncMode(KdSyncConstants.MODE_FULL)
                        .enabled(1)
                        .runOnStartup(1)
                        .sortNo(10)
                        .build(),
                SysSyncTask.builder()
                        .tenantId(tenantId)
                        .taskCode(TASK_BOM)
                        .taskName("BOM 同步")
                        .syncType("BOM")
                        .description("金蝶 BOM 单及用料明细同步到 MES")
                        .scheduleTime("03:30")
                        .syncMode(KdSyncConstants.MODE_INCREMENTAL)
                        .enabled(1)
                        .runOnStartup(0)
                        .sortNo(20)
                        .build(),
                SysSyncTask.builder()
                        .tenantId(tenantId)
                        .taskCode(TASK_MO_TASK)
                        .taskName("生产任务单同步")
                        .syncType("MO_TASK")
                        .description("金蝶生产任务单及商品分录同步到待接受任务池")
                        .scheduleTime("04:00")
                        .syncMode(KdSyncConstants.MODE_INCREMENTAL)
                        .enabled(1)
                        .runOnStartup(0)
                        .sortNo(30)
                        .build()
        );
    }
}
