package com.ybb.mes.tenant.outsource.model.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 批量发外协结果：成功的扎数与被跳过的扎（附原因），避免一扎冲突导致整批回滚。
 */
@Data
public class OutsourceCreateResultVO {

    /** 生成的委外单ID（全部扎冲突时为空） */
    private Long orderId;

    /** 生成的委外单号 */
    private String orderNo;

    /** 成功发出的扎数 */
    private int created;

    /** 被跳过的扎 */
    private List<Skipped> skipped = new ArrayList<>();

    public void addSkipped(Long bundleId, String bundleNo, String reason) {
        Skipped item = new Skipped();
        item.setBundleId(bundleId);
        item.setBundleNo(bundleNo);
        item.setReason(reason);
        skipped.add(item);
    }

    @Data
    public static class Skipped {

        private Long bundleId;

        private String bundleNo;

        private String reason;
    }
}
