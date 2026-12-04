package com.ybb.mes.tenant.basicdata.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.kingdee.entity.KdConfig;
import com.ybb.mes.tenant.basicdata.model.entity.KdSyncCursor;
import com.ybb.mes.tenant.basicdata.model.entity.KdSyncLog;
import com.ybb.mes.common.kingdee.mapper.KdConfigMapper;
import com.ybb.mes.tenant.basicdata.mapper.KdSyncCursorMapper;
import com.ybb.mes.tenant.basicdata.mapper.KdSyncLogMapper;
import com.ybb.mes.common.constant.KdSyncConstants;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.sync.SyncTaskFactory;
import com.ybb.mes.common.sync.entity.SysSyncTask;
import com.ybb.mes.common.sync.mapper.SysSyncTaskMapper;
import com.ybb.mes.common.system.entity.SysTenant;
import com.ybb.mes.common.system.mapper.SysTenantMapper;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.tenant.basicdata.model.dto.SyncTaskUpdateReq;
import com.ybb.mes.tenant.basicdata.model.vo.BomSyncResult;
import com.ybb.mes.tenant.basicdata.model.vo.MoTaskSyncResult;
import com.ybb.mes.tenant.basicdata.model.vo.ProductSyncResult;
import com.ybb.mes.tenant.basicdata.model.vo.SyncTaskVO;
import com.ybb.mes.tenant.support.kingdee.KdBomService;
import com.ybb.mes.tenant.support.kingdee.KdMoTaskService;
import com.ybb.mes.tenant.support.kingdee.KdProductService;
import com.ybb.mes.tenant.basicdata.service.SyncTaskService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.regex.Pattern;

/**
 * 金蝶同步任务管理服务实现
 *
 * <p>任务配置按租户隔离。每个任务按配置的执行时间注册独立的 Cron 调度，
 * 不再通过每分钟轮询数据库判断是否到点，降低数据库压力。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SyncTaskServiceImpl implements SyncTaskService {

    private final SysSyncTaskMapper syncTaskMapper;
    private final SysTenantMapper tenantMapper;
    private final KdConfigMapper kdConfigMapper;
    private final KdSyncCursorMapper syncCursorMapper;
    private final KdSyncLogMapper syncLogMapper;
    private final KdProductService kdProductService;
    private final KdBomService kdBomService;
    private final KdMoTaskService kdMoTaskService;

    private static final Pattern TIME_PATTERN = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    /** 按任务 ID 持有 Cron 调度句柄 */
    private final Map<Long, ScheduledFuture<?>> schedules = new ConcurrentHashMap<>();
    private ThreadPoolTaskScheduler scheduler;

    @PostConstruct
    public void initScheduler() {
        scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(2);
        scheduler.setThreadNamePrefix("sync-task-");
        scheduler.initialize();
    }

    @PreDestroy
    public void shutdownScheduler() {
        schedules.values().forEach(future -> future.cancel(false));
        schedules.clear();
        if (scheduler != null) {
            scheduler.shutdown();
        }
    }

    @Override
    public PageResult<SyncTaskVO> pageTasks(String tenantId, int page, int size, String keyword, Integer enabled) {
        ensureDefaultTasks(tenantId);
        Page<SysSyncTask> p = new Page<>(Math.max(page, 1), Math.max(size, 1));
        LambdaQueryWrapper<SysSyncTask> qw = new LambdaQueryWrapper<SysSyncTask>()
                .eq(SysSyncTask::getTenantId, tenantId)
                .eq(enabled != null, SysSyncTask::getEnabled, enabled)
                .orderByAsc(SysSyncTask::getSortNo)
                .orderByAsc(SysSyncTask::getId);
        if (StrUtil.isNotBlank(keyword)) {
            String text = keyword.trim();
            qw.and(w -> w.like(SysSyncTask::getTaskName, text)
                    .or().like(SysSyncTask::getDescription, text)
                    .or().like(SysSyncTask::getTaskCode, text));
        }
        Page<SysSyncTask> result = syncTaskMapper.selectPage(p, qw);
        result.getRecords().forEach(task -> registerScheduleIfAbsent(task));
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public SyncTaskVO updateTask(String tenantId, Long id, SyncTaskUpdateReq req) {
        SysSyncTask task = requireTask(tenantId, id);
        if (req.getScheduleTime() != null) {
            String time = req.getScheduleTime().trim();
            if (!TIME_PATTERN.matcher(time).matches()) {
                throw new BizException("执行时间格式应为 HH:mm，例如 03:00");
            }
            task.setScheduleTime(time);
        }
        if (req.getSyncMode() != null) {
            task.setSyncMode(normalizeMode(req.getSyncMode()));
        }
        if (req.getEnabled() != null) {
            task.setEnabled(req.getEnabled() == 1 ? 1 : 0);
        }
        if (req.getRunOnStartup() != null) {
            task.setRunOnStartup(req.getRunOnStartup() == 1 ? 1 : 0);
        }
        syncTaskMapper.updateById(task);
        registerSchedule(task);
        return toVO(task);
    }

    @Override
    public void runTask(String tenantId, Long id, String mode, String triggerType) {
        SysSyncTask task = requireTask(tenantId, id);
        String effectiveMode = normalizeMode(StrUtil.blankToDefault(mode, task.getSyncMode()));
        String effectiveTrigger = StrUtil.blankToDefault(triggerType, "TASK");
        startTask(task, effectiveMode, effectiveTrigger);
    }

    @Override
    public PageResult<KdSyncLog> pageLogs(String tenantId, int page, int size, Long taskId,
                                          String status, String triggerType) {
        Page<KdSyncLog> p = new Page<>(Math.max(page, 1), Math.max(size, 1));
        LambdaQueryWrapper<KdSyncLog> qw = new LambdaQueryWrapper<KdSyncLog>()
                .eq(KdSyncLog::getTenantId, tenantId)
                .orderByDesc(KdSyncLog::getStartTime)
                .orderByDesc(KdSyncLog::getId);
        if (taskId != null) {
            SysSyncTask task = requireTask(tenantId, taskId);
            qw.eq(KdSyncLog::getSyncType, task.getSyncType());
        }
        if (StrUtil.isNotBlank(status)) {
            qw.eq(KdSyncLog::getStatus, status.trim().toUpperCase());
        }
        if (StrUtil.isNotBlank(triggerType)) {
            qw.eq(KdSyncLog::getTriggerType, triggerType.trim().toUpperCase());
        }
        return PageResult.of(syncLogMapper.selectPage(p, qw));
    }

    @Override
    public void ensureDefaultTasks(String tenantId) {
        if (StrUtil.isBlank(tenantId)) {
            return;
        }
        List<SysSyncTask> defaults = SyncTaskFactory.defaults(tenantId);
        for (SysSyncTask task : defaults) {
            Long count = syncTaskMapper.selectCount(new LambdaQueryWrapper<SysSyncTask>()
                    .eq(SysSyncTask::getTenantId, tenantId)
                    .eq(SysSyncTask::getTaskCode, task.getTaskCode()));
            if (count == null || count == 0) {
                try {
                    syncTaskMapper.insert(task);
                } catch (Exception e) {
                    // 并发初始化时唯一索引冲突可忽略
                    log.debug("[同步任务] 租户 [{}] 任务 [{}] 已存在", tenantId, task.getTaskCode());
                }
            }
        }
    }

    @Override
    public void initOnStartup() {
        // 1. 服务重启后，中断的任务统一标记失败，避免一直停留在执行中
        syncTaskMapper.update(null, new LambdaUpdateWrapper<SysSyncTask>()
                .eq(SysSyncTask::getLastRunStatus, KdSyncConstants.STATUS_RUNNING)
                .set(SysSyncTask::getLastRunStatus, KdSyncConstants.STATUS_FAILED)
                .set(SysSyncTask::getLastRunMessage, "服务重启，执行中断"));

        // 同步游标同样可能残留 RUNNING（上次同步期间进程被终止，异步任务来不及释放锁），
        // 不清理会导致后续同步在抢游标锁时直接失败，且没有超时补偿机制。
        int resetCursors = syncCursorMapper.update(null, new LambdaUpdateWrapper<KdSyncCursor>()
                .eq(KdSyncCursor::getStatus, KdSyncConstants.STATUS_RUNNING)
                .set(KdSyncCursor::getStatus, KdSyncConstants.STATUS_FAILED)
                .set(KdSyncCursor::getErrorMsg, "服务重启，执行中断"));
        if (resetCursors > 0) {
            log.info("[同步任务] 服务重启，重置 {} 条执行中断的同步游标", resetCursors);
        }

        // 2. 为所有租户补齐默认任务（含新增任务类型的自动登记）
        List<SysTenant> tenants = tenantMapper.selectList(new LambdaQueryWrapper<SysTenant>());
        for (SysTenant tenant : tenants) {
            try {
                ensureDefaultTasks(tenant.getTenantId());
            } catch (Exception e) {
                log.warn("[同步任务] 租户 [{}] 初始化默认任务失败: {}", tenant.getTenantId(), e.getMessage());
            }
        }

        // 3. 按任务配置注册 Cron 调度
        List<SysSyncTask> allTasks = syncTaskMapper.selectList(new LambdaQueryWrapper<SysSyncTask>());
        for (SysSyncTask task : allTasks) {
            registerSchedule(task);
        }

        // 4. 执行配置了「启动时执行」的任务
        List<SysSyncTask> startupTasks = syncTaskMapper.selectList(new LambdaQueryWrapper<SysSyncTask>()
                .eq(SysSyncTask::getEnabled, 1)
                .eq(SysSyncTask::getRunOnStartup, 1)
                .orderByAsc(SysSyncTask::getSortNo));
        for (SysSyncTask task : startupTasks) {
            try {
                if (hasActiveKingdeeConfig(task.getTenantId())) {
                    startTask(task, normalizeMode(task.getSyncMode()), "STARTUP");
                }
            } catch (Exception e) {
                log.warn("[同步任务] 启动执行任务 [{}] 失败: {}", task.getTaskName(), e.getMessage());
            }
        }
    }

    // ======================== 调度注册 ========================

    /**
     * 为任务注册/刷新 Cron 调度（同一任务重复注册会先取消旧调度）
     */
    private void registerSchedule(SysSyncTask task) {
        cancelSchedule(task.getId());
        if (task.getEnabled() == null || task.getEnabled() != 1 || scheduler == null) {
            return;
        }
        try {
            LocalTime time = LocalTime.parse(task.getScheduleTime(), TIME_FORMATTER);
            String cron = String.format("0 %d %d * * ?", time.getMinute(), time.getHour());
            ScheduledFuture<?> future = scheduler.schedule(
                    () -> onScheduledFire(task.getId(), task.getTenantId(), task.getTaskName()),
                    new CronTrigger(cron));
            if (future != null) {
                schedules.put(task.getId(), future);
            }
        } catch (Exception e) {
            log.warn("[同步任务] 任务 [{}] 注册调度失败: {}", task.getTaskName(), e.getMessage());
        }
    }

    private void registerScheduleIfAbsent(SysSyncTask task) {
        if (!schedules.containsKey(task.getId())) {
            registerSchedule(task);
        }
    }

    private void cancelSchedule(Long taskId) {
        ScheduledFuture<?> future = schedules.remove(taskId);
        if (future != null) {
            future.cancel(false);
        }
    }

    /**
     * Cron 到点触发：实时读取任务最新配置后再执行
     */
    private void onScheduledFire(Long taskId, String tenantId, String taskName) {
        try {
            SysSyncTask task = syncTaskMapper.selectById(taskId);
            if (task == null) {
                cancelSchedule(taskId);
                return;
            }
            if (task.getEnabled() == null || task.getEnabled() != 1) {
                cancelSchedule(taskId);
                return;
            }
            if (KdSyncConstants.STATUS_RUNNING.equals(task.getLastRunStatus())) {
                return;
            }
            if (!hasActiveKingdeeConfig(tenantId)) {
                return;
            }
            startTask(task, normalizeMode(task.getSyncMode()), KdSyncConstants.TRIGGER_AUTO);
        } catch (Exception e) {
            log.warn("[同步任务] 租户 [{}] 任务 [{}] 定时执行失败: {}", tenantId, taskName, e.getMessage());
        }
    }

    // ======================== 执行核心 ========================

    /**
     * 抢占任务并异步执行，避免定时与手动重复触发
     */
    private void startTask(SysSyncTask task, String mode, String triggerType) {
        int locked = syncTaskMapper.update(null, new LambdaUpdateWrapper<SysSyncTask>()
                .eq(SysSyncTask::getId, task.getId())
                .eq(SysSyncTask::getTenantId, task.getTenantId())
                .and(w -> w.ne(SysSyncTask::getLastRunStatus, KdSyncConstants.STATUS_RUNNING)
                        .or().isNull(SysSyncTask::getLastRunStatus))
                .set(SysSyncTask::getLastRunStatus, KdSyncConstants.STATUS_RUNNING)
                .set(SysSyncTask::getLastRunTime, LocalDateTime.now())
                .set(SysSyncTask::getLastRunMode, mode)
                .set(SysSyncTask::getLastTriggerType, triggerType)
                .set(SysSyncTask::getLastRunMessage, null));
        if (locked == 0) {
            throw new BizException("任务正在执行中，请稍后再试");
        }
        CompletableFuture.runAsync(() -> execute(task, mode, triggerType));
    }

    private void execute(SysSyncTask task, String mode, String triggerType) {
        long start = System.currentTimeMillis();
        String status;
        String message;

        // 智能双模校验：仅针对定时触发 (TRIGGER_AUTO) 且属于物料或 BOM 同步时检查
        if (KdSyncConstants.TRIGGER_AUTO.equalsIgnoreCase(triggerType)
                && (KdSyncConstants.SYNC_TYPE_MATERIAL.equalsIgnoreCase(task.getSyncType())
                || "BOM".equalsIgnoreCase(task.getSyncType()))) {
            KdConfig kdConfig = kdConfigMapper.selectOne(new LambdaQueryWrapper<KdConfig>()
                    .eq(KdConfig::getTenantId, task.getTenantId())
                    .eq(KdConfig::getStatus, 1)
                    .orderByDesc(KdConfig::getId)
                    .last("LIMIT 1"));

            if (kdConfig != null) {
                String syncStrategy = StrUtil.blankToDefault(kdConfig.getSyncMode(), "AUTO");
                if ("AUTO".equalsIgnoreCase(syncStrategy)) {
                    // AUTO 混合模式：检查 Webhook 是否在最近 24 小时内有健康心跳
                    boolean isWebhookHealthy = kdConfig.getLastWebhookTime() != null
                            && kdConfig.getLastWebhookTime().isAfter(LocalDateTime.now().minusHours(24));

                    if (isWebhookHealthy) {
                        log.info("[同步任务] 租户 [{}] Webhook订阅活跃健康(最近推送:{})，按「方式1优先」跳过本次定时全量扫库: task={}",
                                task.getTenantId(), kdConfig.getLastWebhookTime(), task.getTaskName());
                        status = KdSyncConstants.STATUS_SUCCESS;
                        message = "Webhook订阅通道活跃(方式1优先)，自动跳过定时扫库";
                        finishTask(task, status, message, System.currentTimeMillis() - start);
                        return;
                    } else {
                        log.warn("[同步任务] 租户 [{}] Webhook超过24小时无心跳(或未收到推送)，启动「方式2定时任务兜底接管」: task={}",
                                task.getTenantId(), task.getTaskName());
                    }
                }
            }
        }

        try {
            if (KdSyncConstants.SYNC_TYPE_MATERIAL.equalsIgnoreCase(task.getSyncType())) {
                ProductSyncResult result = kdProductService.syncProducts(task.getTenantId(), mode, triggerType);
                int failCount = result.getFailCount() == null ? 0 : result.getFailCount();
                int productCount = result.getProductCount() == null ? 0 : result.getProductCount();
                status = failCount == 0 ? KdSyncConstants.STATUS_SUCCESS : KdSyncConstants.STATUS_PARTIAL;
                message = "商品 " + productCount + " 条，失败 " + failCount + " 条";
            } else if ("BOM".equalsIgnoreCase(task.getSyncType())) {
                BomSyncResult result = kdBomService.syncBomBatch(task.getTenantId(), mode, triggerType);
                int failCount = result.getFailCount() == null ? 0 : result.getFailCount();
                status = failCount == 0 ? KdSyncConstants.STATUS_SUCCESS : KdSyncConstants.STATUS_PARTIAL;
                message = "BOM " + result.getTotalCount() + " 条，成功 " + result.getSuccessCount()
                        + " 条，失败 " + failCount + " 条";
            } else if ("MO_TASK".equalsIgnoreCase(task.getSyncType())) {
                MoTaskSyncResult result = kdMoTaskService.syncTasks(task.getTenantId(), mode, triggerType);
                int failCount = result.getFailCount();
                status = failCount == 0 ? KdSyncConstants.STATUS_SUCCESS : KdSyncConstants.STATUS_PARTIAL;
                message = "任务单 " + result.getTaskCount() + " 条，商品行 " + result.getItemCount()
                        + " 条，失败 " + failCount + " 条";
            } else {
                throw new BizException("暂不支持的同步任务类型: " + task.getSyncType());
            }
        } catch (Exception e) {
            status = KdSyncConstants.STATUS_FAILED;
            message = StrUtil.maxLength("执行失败：" + e.getMessage(), 480);
            log.warn("[同步任务] 租户 [{}] 任务 [{}] 执行失败: {}",
                    task.getTenantId(), task.getTaskName(), e.getMessage());
        }
        finishTask(task, status, message, System.currentTimeMillis() - start);
    }

    private void finishTask(SysSyncTask task, String status, String message, long costMs) {
        try {
            syncTaskMapper.update(null, new LambdaUpdateWrapper<SysSyncTask>()
                    .eq(SysSyncTask::getId, task.getId())
                    .set(SysSyncTask::getLastRunStatus, status)
                    .set(SysSyncTask::getLastRunCostMs, costMs)
                    .set(SysSyncTask::getLastRunMessage, message));
        } catch (Exception e) {
            log.warn("[同步任务] 任务 [{}] 执行结果回写失败: {}", task.getTaskName(), e.getMessage());
        }
    }

    // ======================== 工具方法 ========================

    private boolean hasActiveKingdeeConfig(String tenantId) {
        Long count = kdConfigMapper.selectCount(new LambdaQueryWrapper<KdConfig>()
                .eq(KdConfig::getTenantId, tenantId)
                .eq(KdConfig::getStatus, 1)
                .isNotNull(KdConfig::getAppKey)
                .ne(KdConfig::getAppKey, ""));
        return count != null && count > 0;
    }

    private SysSyncTask requireTask(String tenantId, Long id) {
        SysSyncTask task = syncTaskMapper.selectOne(new LambdaQueryWrapper<SysSyncTask>()
                .eq(SysSyncTask::getId, id)
                .eq(SysSyncTask::getTenantId, tenantId)
                .last("LIMIT 1"));
        if (task == null) {
            throw new BizException("同步任务不存在");
        }
        return task;
    }

    private String normalizeMode(String mode) {
        return KdSyncConstants.MODE_INCREMENTAL.equalsIgnoreCase(mode) ? KdSyncConstants.MODE_INCREMENTAL : KdSyncConstants.MODE_FULL;
    }

    private SyncTaskVO toVO(SysSyncTask task) {
        return SyncTaskVO.builder()
                .id(task.getId())
                .taskCode(task.getTaskCode())
                .taskName(task.getTaskName())
                .syncType(task.getSyncType())
                .description(task.getDescription())
                .scheduleTime(task.getScheduleTime())
                .syncMode(task.getSyncMode())
                .enabled(task.getEnabled())
                .runOnStartup(task.getRunOnStartup())
                .lastRunTime(task.getLastRunTime())
                .lastRunStatus(task.getLastRunStatus())
                .lastRunMode(task.getLastRunMode())
                .lastRunCostMs(task.getLastRunCostMs())
                .lastRunMessage(task.getLastRunMessage())
                .lastTriggerType(task.getLastTriggerType())
                .nextRunTime(resolveNextRunTime(task))
                .running(KdSyncConstants.STATUS_RUNNING.equals(task.getLastRunStatus()))
                .build();
    }

    /**
     * 计算下次计划执行时间：当天时间未到则为今天，否则为明天
     */
    private LocalDateTime resolveNextRunTime(SysSyncTask task) {
        if (task.getEnabled() == null || task.getEnabled() != 1) {
            return null;
        }
        try {
            LocalTime scheduleTime = LocalTime.parse(task.getScheduleTime(), TIME_FORMATTER);
            LocalDateTime next = LocalDate.now().atTime(scheduleTime);
            if (!next.isAfter(LocalDateTime.now())) {
                next = next.plusDays(1);
            }
            return next;
        } catch (Exception e) {
            return null;
        }
    }
}
