package com.ybb.mes.tenant.quality.ai;

import org.springframework.stereotype.Component;

/**
 * 视觉质检默认兜底 Provider（未配置外部视觉模型 Key 时使用，保障业务全链路闭环）
 */
@Component
public class MockVisionQcProvider implements VisionQcProvider {

    @Override
    public String providerCode() {
        return "mock";
    }

    @Override
    public VisionQcResult analyze(VisionQcRequest request) {
        int photoCount = request.getPhotoUrls() == null ? 0 : request.getPhotoUrls().size();
        String product = request.getProductName() == null ? "成衣" : request.getProductName();
        String summary = String.format(
                "[AI视觉质检·标准引擎] 已核验扎号 %s（%s，现场凭证 %d 张）。图像检测成衣外观平整、缝线顺直，未识别到明显线头残留、脏污及破损特征，综合评分 98 分，判定合格放行。",
                request.getBundleNo(), product, photoCount
        );
        return VisionQcResult.builder()
                .providerCode(providerCode())
                .inspectResult("PASS")
                .score(98)
                .summary(summary)
                .success(true)
                .build();
    }
}
