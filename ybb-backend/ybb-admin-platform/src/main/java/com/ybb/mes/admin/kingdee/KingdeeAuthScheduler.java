package com.ybb.mes.admin.kingdee;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 金蝶密钥自动更新任务
 *
 * <p>金蝶 app_secret 每日刷新，本地保存的密钥会失效，因此：
 * <ul>
 *     <li>应用启动时（每天首次启动）对开启「自动更新密钥」的租户同步一次；</li>
 *     <li>每天 00:10 定时再兜底同步一次，避免服务长期不重启导致密钥过期；</li>
 *     <li>同一租户当天已成功同步过则跳过。</li>
 * </ul>
 */
@Slf4j
@Component
@Order(100)
@RequiredArgsConstructor
public class KingdeeAuthScheduler implements CommandLineRunner {

    private final KingdeeAuthService kingdeeAuthService;

    @Override
    public void run(String... args) {
        try {
            kingdeeAuthService.autoSyncAuth("startup");
        } catch (Exception e) {
            log.warn("启动时自动更新金蝶密钥异常：{}", e.getMessage());
        }
    }

    /** 每天 00:10 执行密钥同步 */
    @Scheduled(cron = "0 10 0 * * ?")
    public void dailySync() {
        try {
            kingdeeAuthService.autoSyncAuth("daily");
        } catch (Exception e) {
            log.warn("定时自动更新金蝶密钥异常：{}", e.getMessage());
        }
    }
}
