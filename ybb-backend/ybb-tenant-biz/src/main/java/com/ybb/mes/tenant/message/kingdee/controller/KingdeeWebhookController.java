package com.ybb.mes.tenant.message.kingdee.controller;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ybb.mes.common.constant.BizMessageType;
import com.ybb.mes.common.kingdee.entity.KdConfig;
import com.ybb.mes.common.kingdee.mapper.KdConfigMapper;
import com.ybb.mes.common.bom.entity.MdBom;
import com.ybb.mes.common.product.entity.MdProduct;
import com.ybb.mes.common.system.entity.SysUser;
import com.ybb.mes.common.system.mapper.SysUserMapper;
import com.ybb.mes.tenant.support.kingdee.KdBomService;
import com.ybb.mes.tenant.support.kingdee.KdProductService;
import com.ybb.mes.tenant.message.kingdee.dto.KingdeeWebhookReq;
import com.ybb.mes.tenant.message.kingdee.dto.KingdeeWebhookResp;
import com.ybb.mes.tenant.message.model.dto.BizMessageDTO;
import com.ybb.mes.tenant.message.model.dto.MessageTarget;
import com.ybb.mes.tenant.message.service.BizMessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;

/**
 * 金蝶云星辰 Webhook 接收网关 (严格按照金蝶官方规范实现)
 */
@Slf4j
@Tag(name = "金蝶云星辰 - Webhook 消息订阅接收端")
@RestController
@RequestMapping("/api/kingdee/webhook")
@RequiredArgsConstructor
public class KingdeeWebhookController {

    private final BizMessageService bizMessageService;
    private final KdConfigMapper kdConfigMapper;
    private final SysUserMapper sysUserMapper;
    private final KdProductService kdProductService;
    private final KdBomService kdBomService;

    @Operation(summary = "接收金蝶消息订阅推送事件")
    @PostMapping("/event")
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
        log.info("[KingdeeWebhook] 收到金蝶推送: bizType={}, msgId={}, accountId={}, operation={}",
                effectiveBizType, req.getMsgId(), req.getAccountId(), req.getOperation());

        // 1. 查找对应的 MES 租户
        String tenantId = resolveTenantId(req.getAccountId(), clientId);

        // 2. 刷新租户金蝶 Webhook 心跳时间（证明订阅通道活跃健康）
        updateWebhookHeartbeat(tenantId);

        // 3. 毫秒级直接响应金蝶成功报文（绝不能阻塞，防止超时被金蝶降级拉黑）
        KingdeeWebhookResp resp = KingdeeWebhookResp.success(effectiveBizType);

        // 4. 异步执行「方式 1: 实时精准单条同步 + 系统内通知投递」
        CompletableFuture.runAsync(() -> {
            try {
                handleEventSyncAndNotify(tenantId, effectiveBizType, req);
            } catch (Exception e) {
                log.error("[KingdeeWebhook] 异步处理精准同步或转换系统内通知失败: msgId={}", req.getMsgId(), e);
            }
        });

        return resp;
    }

    private void updateWebhookHeartbeat(String tenantId) {
        try {
            kdConfigMapper.update(null, new LambdaUpdateWrapper<KdConfig>()
                    .eq(KdConfig::getTenantId, tenantId)
                    .set(KdConfig::getLastWebhookTime, LocalDateTime.now()));
        } catch (Exception e) {
            log.warn("[KingdeeWebhook] 刷新租户 [{}] Webhook 心跳异常: {}", tenantId, e.getMessage());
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

    private void handleEventSyncAndNotify(String tenantId, String bizType, KingdeeWebhookReq req) {
        String number = extractNumber(req.getData());
        String id = extractId(req.getData());
        String opName = formatOperation(req.getOperation());

        // 系统后台处理金蝶同步修改，不直接向用户推送原始金蝶日志；
        // 修改完成以后，由各领域服务自动比对并在检测到实质基础信息变动时形成内部通知，精准投递跟单员
        try {
            if ("bd_material".equalsIgnoreCase(bizType)) {
                log.info("[KingdeeWebhook] 系统接收商品物料事件并执行后台同步修改: tenantId={}, id={}, number={}", tenantId, id, number);
                kdProductService.syncProductSingle(tenantId, id, number);
            } else if ("eng_bom".equalsIgnoreCase(bizType) || StrUtil.containsIgnoreCase(bizType, "bom")) {
                log.info("[KingdeeWebhook] 系统接收 BOM 事件并执行后台同步修改: tenantId={}, id={}, number={}", tenantId, id, number);
                kdBomService.syncBomSingle(tenantId, id, number);
            } else {
                log.info("[KingdeeWebhook] 系统接收其他金蝶业务事件，由后台消费记录，不打扰前端用户: bizType={}, op={}, number={}",
                        bizType, opName, number);
            }
        } catch (Exception e) {
            log.error("[KingdeeWebhook] 后台自动同步修改异常: bizType={}, id={}, number={}", bizType, id, number, e);
        }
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

    private String formatOperation(String op) {
        if ("insert".equalsIgnoreCase(op)) return "新增";
        if ("update".equalsIgnoreCase(op)) return "变更/审核";
        if ("delete".equalsIgnoreCase(op)) return "删除";
        return StrUtil.blankToDefault(op, "变动");
    }

    private String formatBizType(String bizType) {
        if ("bd_material".equalsIgnoreCase(bizType)) return "商品物料";
        if ("eng_bom".equalsIgnoreCase(bizType) || StrUtil.containsIgnoreCase(bizType, "bom")) return "BOM";
        if (StrUtil.containsIgnoreCase(bizType, "mo")) return "生产任务";
        if (StrUtil.containsIgnoreCase(bizType, "sal")) return "销售单据";
        if (StrUtil.containsIgnoreCase(bizType, "pur")) return "采购单据";
        return StrUtil.blankToDefault(bizType, "单据");
    }
}
