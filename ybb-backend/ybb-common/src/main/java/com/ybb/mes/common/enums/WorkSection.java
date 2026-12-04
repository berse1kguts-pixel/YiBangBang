package com.ybb.mes.common.enums;

/**
 * 生产工段。
 */
public enum WorkSection {

    /** 裁剪 */
    CUT("CUT"),
    /** 缝制 */
    SEW("SEW"),
    /** 后道 */
    PACK("PACK");

    private final String code;

    WorkSection(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static WorkSection of(String code) {
        for (WorkSection value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

    /**
     * 按工序编码前缀判断所属工段（CUT/SEW/PACK），无法判断时返回 null，由调用方决定默认值。
     */
    public static WorkSection ofStepCode(String stepCode) {
        if (stepCode == null) {
            return null;
        }
        for (WorkSection section : values()) {
            if (stepCode.startsWith(section.code)) {
                return section;
            }
        }
        return null;
    }

    /** 判断给定码值是否等于当前工段 */
    public boolean is(String code) {
        return this.code.equals(code);
    }
}
