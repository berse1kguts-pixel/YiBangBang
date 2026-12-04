package com.ybb.mes.gateway.controller;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.ybb.mes.common.kingdee.dto.KingdeeWebhookReq;
import com.ybb.mes.common.kingdee.dto.KingdeeWebhookResp;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

/**
 * 独立开放网关 - 金蝶云星辰 Webhook 收件箱控制器
 * <p>网关作为最外层公网收件人：毫秒级应答金蝶平台防超时拉黑，仅将原始报文安全落入 kingdee_webhook_buffer 缓冲表，
 * 核心业务数据的解析与同步由主服务内网 Worker 消费，网关零业务库全权访问。
 */
@Slf4j
@Tag(name = "开放网关 - 金蝶云星辰 Webhook 收件箱")
@RestController
@RequiredArgsConstructor
public class GatewayKingdeeWebhookController {

    private static final String INSERT_BUFFER_SQL = """
            INSERT INTO kingdee_webhook_buffer (
                msg_id, account_id, client_id, biz_type, operation,
                payload, signature, timestamp, nonce,
                consume_status, retry_count, created_time
            ) VALUES (
                ?, ?, ?, ?, ?,
                ?, ?, ?, ?,
                0, 0, NOW()
            )
            ON DUPLICATE KEY UPDATE
                retry_count = retry_count + 1,
                signature = VALUES(signature),
                timestamp = VALUES(timestamp),
                nonce = VALUES(nonce)
            """;

    private final JdbcTemplate jdbcTemplate;

    @Operation(summary = "接收金蝶消息推送事件并写入缓冲收件箱")
    @PostMapping({"/api/open/kingdee/webhook/event", "/api/kingdee/webhook/event"})
    public KingdeeWebhookResp handleWebhook(
            @RequestParam(required = false) String bizType,
            @RequestParam(required = false) String msgId,
            @RequestHeader(value = "X-Api-ClientID", required = false) String clientId,
            @RequestHeader(value = "X-Api-TimeStamp", required = false) String timestamp,
            @RequestHeader(value = "X-Api-Nonce", required = false) String nonce,
            @RequestHeader(value = "X-Api-Signature", required = false) String signature,
            @RequestBody KingdeeWebhookReq req
    ) {
        String effectiveBizType = StrUtil.blankToDefault(req.getBizType(), bizType);
        String effectiveMsgId = StrUtil.blankToDefault(req.getMsgId(), StrUtil.blankToDefault(msgId, IdUtil.fastSimpleUUID()));
        String accountId = req.getAccountId();
        String operation = req.getOperation();
        String payloadJson = JSON.toJSONString(req);

        log.info("[GatewayKingdeeWebhook] 收到外部金蝶推送入缓冲: msgId={}, bizType={}, accountId={}, op={}",
                effectiveMsgId, effectiveBizType, accountId, operation);

        try {
            jdbcTemplate.update(
                    INSERT_BUFFER_SQL,
                    effectiveMsgId,
                    accountId,
                    clientId,
                    StrUtil.blankToDefault(effectiveBizType, "unknown"),
                    operation,
                    payloadJson,
                    signature,
                    timestamp,
                    nonce
            );
        } catch (Exception e) {
            log.error("[GatewayKingdeeWebhook] 写入 kingdee_webhook_buffer 异常: msgId={}", effectiveMsgId, e);
            return KingdeeWebhookResp.fail(effectiveBizType, "收件箱落盘异常: " + e.getMessage());
        }

        // 毫秒级极速响应金蝶成功报文，防金蝶平台降级
        return KingdeeWebhookResp.success(effectiveBizType);
    }
}
