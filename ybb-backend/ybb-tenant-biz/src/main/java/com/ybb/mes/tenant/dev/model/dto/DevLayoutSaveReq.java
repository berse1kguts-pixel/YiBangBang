package com.ybb.mes.tenant.dev.model.dto;

import lombok.Data;

import java.util.List;

/**
 * 款式制版说明与工艺保存入参
 */
@Data
public class DevLayoutSaveReq {

    /** 关联开发项目ID */
    private Long projectId;

    private String silhouette;

    private String fabricFeature;

    private String craftRequirement;

    /** 部位放码尺寸（内联编辑表格） */
    private List<SizeParam> sizeParams;

    /** 工艺详细说明富文本 HTML */
    private String craftDescRich;

    @Data
    public static class SizeParam {
        /** 部位名称，如 胸围 / 衣长 / 肩宽 / 袖长 */
        private String part;
        /** 尺码档，如 S / M / L */
        private String sizeLabel;
        /** 数值 */
        private String value;
        /** 单位，默认 cm */
        private String unit;
        private String remark;
    }
}
