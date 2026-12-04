package com.ybb.mes.tenant.support;

import com.ybb.mes.tenant.basicdata.service.SyncTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 金蝶同步任务启动器
 *
 * <p>任务调度由服务层按每个任务配置的执行时间注册独立 Cron，
 * 不再通过定时轮询数据库扫描到点任务。
 */
@Slf4j
@Component
@Order(300)
@RequiredArgsConstructor
public class SyncTaskScheduler implements CommandLineRunner {

    private final SyncTaskService syncTaskService;

    @Override
    public void run(String... args) {
        try {
            syncTaskService.initOnStartup();
        } catch (Exception e) {
            log.warn("[同步任务] 启动初始化失败: {}", e.getMessage());
        }
    }
}
