package com.ybb.mes.tenant.message.kingdee.worker;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ybb.mes.common.kingdee.dto.KingdeeWebhookReq;
import com.ybb.mes.common.kingdee.entity.KdConfig;
import com.ybb.mes.common.kingdee.mapper.KdConfigMapper;
import com.ybb.mes.tenant.support.kingdee.KdBomService;
import com.ybb.mes.tenant.support.kingdee.KdProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 金蝶云星辰 Webhook 缓冲收件箱内网异步消费 Worker
 * <p>定时从 kingdee_webhook_buffer 捞取外部金蝶推送事件，在内网主服务中安全比对并同步物料、BOM 等业务主数据，
 * 彻底将业务修改与主库写入权限锁在内网主服务。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KingdeeWebhookConsumerWorker {

    private static final String SELECT_PENDING_SQL = """
            SELECT id, msg_id, account_id, client_id, biz_type, operation, payload, retry_count
            FROM kingdee_webhook_buffer
            WHERE consume_status = 0
            ORDER BY id ASC
            LIMIT 50
            """;

    private static final String MARK_SUCCESS_SQL = """
            UPDATE kingdee_webhook_buffer
            SET consume_status = 1, consume_time = NOW(), error_msg = NULL
            WHERE id = ?
            """;

    private static final String MARK_FAIL_SQL = """
            UPDATE kingdee_webhook_buffer
            SET retry_count = retry_count + 1,
                error_msg = ?,
                consume_status = CASE WHEN retry_count >= 3 THEN 2 ELSE 0 END
            WHERE id = ?
            """;

    private final JdbcTemplate jdbcTemplate;
    private final KdConfigMapper kdConfigMapper;
    private final KdProductService kdProductService;
    private final KdBomService kdBomService;

    @Scheduled(fixedDelay = 2000)
    public void consumePendingWebhookEvents() {
        List<Map<String, Object>> rows;
        try {
            rows = jdbcTemplate.queryForList(SELECT_PENDING_SQL);
        } catch (Exception e) {
            log.warn("[KingdeeWebhookConsumer] 查询待消费金蝶缓冲异常: {}", e.getMessage());
            return;
        }

        if (rows.isEmpty()) {
            return;
        }

        for (Map<String, Object> r : rows) {
            Long bufferId = ((Number) r.get("id")).longValue();
            String msgId = (String) r.get("msg_id");
            String accountId = (String) r.get("account_id");
            String clientId = (String) r.get("client_id");
            String bizType = (String) r.get("biz_type");
            String payloadJson = (String) r.get("payload");

            try {
                processSingleEvent(bufferId, msgId, accountId, clientId, bizType, payloadJson);
                jdbcTemplate.update(MARK_SUCCESS_SQL, bufferId);
            } catch (Exception ex) {
                log.error("[KingdeeWebhookConsumer] 消费金蝶事件失败: bufferId={}, msgId={}", bufferId, msgId, ex);
                String errMsg = StrUtil.sub(ex.getMessage(), 0, 450);
                jdbcTemplate.update(MARK_FAIL_SQL, errMsg, bufferId);
            }
        }
    }

    private void processSingleEvent(Long bufferId, String msgId, String accountId, String clientId, String bizType, String payloadJson) {
        KingdeeWebhookReq req = null;
        if (StrUtil.isNotBlank(payloadJson)) {
            try {
                req = JSON.parseObject(payloadJson, KingdeeWebhookReq.class);
            } catch (Exception ignored) {
            }
        }

        // 1. 查找匹配的租户
        String tenantId = resolveTenantId(accountId, clientId);

        // 2. 刷新租户金蝶 Webhook 心跳
        updateWebhookHeartbeat(tenantId);

        if (req == null) {
            log.info("[KingdeeWebhookConsumer] 报文无有效数据体，仅刷新心跳完成: bufferId={}, msgId={}", bufferId, msgId);
            return;
        }

        // 3. 执行单条精准业务单据同步
        String number = extractNumber(req.getData());
        String id = extractId(req.getData());

        if ("bd_material".equalsIgnoreCase(bizType)) {
            log.info("[KingdeeWebhookConsumer] 同步物料档案: tenantId={}, id={}, number={}", tenantId, id, number);
            kdProductService.syncProductSingle(tenantId, id, number);
        } else if ("eng_bom".equalsIgnoreCase(bizType) || StrUtil.containsIgnoreCase(bizType, "bom")) {
            log.info("[KingdeeWebhookConsumer] 同步 BOM 清单: tenantId={}, id={}, number={}", tenantId, id, number);
            kdBomService.syncBomSingle(tenantId, id, number);
        } else {
            log.info("[KingdeeWebhookConsumer] 记录通用业务事件: tenantId={}, bizType={}, id={}, number={}",
                    tenantId, bizType, id, number);
        }
    }

    private void updateWebhookHeartbeat(String tenantId) {
        try {
            kdConfigMapper.update(null, new LambdaUpdateWrapper<KdConfig>()
                    .eq(KdConfig::getTenantId, tenantId)
                    .set(KdConfig::getLastWebhookTime, LocalDateTime.now()));
        } catch (Exception e) {
            log.warn("[KingdeeWebhookConsumer] 刷新租户 [{}] 心跳异常: {}", tenantId, e.getMessage());
        }
    }

    private String resolveTenantId(String accountId, String clientId) {
        if (StrUtil.isNotBlank(accountId)) {
            KdConfig cfg = kdConfigMapper.selectOne(new LambdaQueryWrapper<KdConfig>()
                    .eq(KdConfig::getAccountId, accountId)
                    .eq(KdConfig::getStatus, 1)
                    .last("LIMIT 1"));
            if (cfg != null && StrUtil.isNotBlank(cfg.getTenantId())) {
                return cfg.getTenantId();
            }
        }
        if (StrUtil.isNotBlank(clientId)) {
            KdConfig cfg = kdConfigMapper.selectOne(new LambdaQueryWrapper<KdConfig>()
                    .eq(KdConfig::getClientId, clientId)
                    .eq(KdConfig::getStatus, 1)
                    .last("LIMIT 1"));
            if (cfg != null && StrUtil.isNotBlank(cfg.getTenantId())) {
                return cfg.getTenantId();
            }
        }
        return "default";
    }

    private String extractNumber(Object data) {
        if (data == null) return "未知编号";
        try {
            JSONObject json = JSON.parseObject(JSON.toJSONString(data));
            if (json.containsKey("number")) return json.getString("number");
            if (json.containsKey("bill_no")) return json.getString("bill_no");
            if (json.containsKey("id")) return json.getString("id");
        } catch (Exception ignored) {
        }
        return String.valueOf(data);
    }

    private String extractId(Object data) {
        if (data == null) return null;
        try {
            JSONObject json = JSON.parseObject(JSON.toJSONString(data));
            if (json.containsKey("id")) return json.getString("id");
        } catch (Exception ignored) {
        }
        return null;
    }
}
