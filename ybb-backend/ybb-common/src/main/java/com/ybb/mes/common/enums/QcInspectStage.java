package com.ybb.mes.common.enums;

/**
 * 质检环节（裁片/缝制/整烫/包装/安全），与生产工段区分。
 */
public enum QcInspectStage {

    /** 裁剪 */
    CUT("CUT"),
    /** 缝制 */
    SEWING("SEWING"),
    /** 后道包装 */
    PACK("PACK"),
    /** 整烫 */
    IRON("IRON"),
    /** 安全 */
    SAFETY("SAFETY");

    private final String code;

    QcInspectStage(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static QcInspectStage of(String code) {
        for (QcInspectStage value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

    /** 判断给定码值是否等于当前环节 */
    public boolean is(String code) {
        return this.code.equals(code);
    }
}
