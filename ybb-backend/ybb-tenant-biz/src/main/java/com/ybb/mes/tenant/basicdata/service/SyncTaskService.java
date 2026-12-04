package com.ybb.mes.tenant.basicdata.service;

import com.ybb.mes.tenant.basicdata.model.entity.KdSyncLog;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.basicdata.model.dto.SyncTaskUpdateReq;
import com.ybb.mes.tenant.basicdata.model.vo.SyncTaskVO;

/**
 * 金蝶同步任务管理服务
 */
public interface SyncTaskService {

    /** 任务分页（含下次执行时间） */
    PageResult<SyncTaskVO> pageTasks(String tenantId, int page, int size, String keyword, Integer enabled);

    /** 修改任务配置 */
    SyncTaskVO updateTask(String tenantId, Long id, SyncTaskUpdateReq req);

    /**
     * 触发任务执行（异步，立即返回）
     *
     * @param mode        FULL / INCREMENTAL，为空时使用任务配置
     * @param triggerType MANUAL / TASK / AUTO / STARTUP
     */
    void runTask(String tenantId, Long id, String mode, String triggerType);

    /** 分页查询执行记录（全部任务） */
    PageResult<KdSyncLog> pageLogs(String tenantId, int page, int size, Long taskId, String status, String triggerType);

    /** 为指定租户补齐默认任务 */
    void ensureDefaultTasks(String tenantId);

    /** 启动时初始化：重置中断任务、补齐默认任务、注册调度并执行开机任务 */
    void initOnStartup();
}
