package com.ybb.mes.tenant.support.kingdee;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.ybb.mes.adapter.kingdee.connector.KingdeeConnector;
import com.ybb.mes.adapter.kingdee.sdk.entity.sys.message.OutsideMsgRequest;
import com.ybb.mes.tenant.message.kingdee.service.KingdeeOutsideMsgService;
import com.ybb.mes.tenant.support.KdCredentialProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class KingdeeOutsideMsgServiceImpl implements KingdeeOutsideMsgService {

    private final KingdeeConnector kingdeeConnector;
    private final KdCredentialProvider credentialProvider;

    @Override
    public boolean sendOutsideMsg(String tenantId, String title, String content, List<String> receivers, List<String> channels) {
        if (StrUtil.isBlank(tenantId) || StrUtil.isBlank(title) || CollUtil.isEmpty(receivers)) {
            log.warn("[KingdeeOutsideMsg] 参数不完整，取消推送: tenantId={}, title={}, receivers={}", tenantId, title, receivers);
            return false;
        }

        List<String> targetChannels = CollUtil.isNotEmpty(channels) ? channels : List.of("XXZX", "APP");
        OutsideMsgRequest req = OutsideMsgRequest.builder()
                .title(title)
                .content(content)
                .receivers(receivers)
                .channel(targetChannels)
                .build();

        try {
            JSONObject res = kingdeeConnector.system(credentialProvider.load(tenantId)).sendOutsideMsg(req);
            log.info("[KingdeeOutsideMsg] 调用金蝶第三方消息结果: tenantId={}, title={}, resp={}", tenantId, title, res);

            if (res != null) {
                Integer errcode = res.getInteger("errcode");
                if (errcode != null && errcode == 0) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            log.error("[KingdeeOutsideMsg] 推送金蝶第三方消息异常: tenantId={}, title={}", tenantId, title, e);
            return false;
        }
    }

    @Override
    public boolean sendOutsideMsg(String tenantId, String title, String content, List<String> receivers) {
        return sendOutsideMsg(tenantId, title, content, receivers, null);
    }
}
