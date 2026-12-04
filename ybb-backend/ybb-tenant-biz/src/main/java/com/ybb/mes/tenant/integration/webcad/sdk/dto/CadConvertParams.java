package com.ybb.mes.tenant.integration.webcad.sdk.dto;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DWG 转 OCF 请求体（见接口手册 2.3）。
 *
 * <p>报文字段集中在此处定义：网关版本字段命名不同时只调整本类 {@code @JSONField}，
 * 业务层与上层服务无需改动。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CadConvertParams {

    /** 文件名称，必填 */
    @JSONField(name = "fileName")
    private String fileName;

    /** 文件下载 URL 地址（与 fileBase64 二选一），面向上传的 CAD 原图 */
    @JSONField(name = "fileUrl")
    private String fileUrl;

    /** 文件流 Base64（与 fileUrl 二选一） */
    @JSONField(name = "fileBase64")
    private String fileBase64;

    /** 布局名称，非必填；为空时转换模型空间 */
    @JSONField(name = "layout")
    private String layout;

    /** 生成的 ocf 文件名称，非必填；不填采用系统默认规则 */
    @JSONField(name = "ocfName")
    private String ocfName;

    /** 异步转码完成回调 URL，非必填 */
    @JSONField(name = "notifyUrl")
    private String notifyUrl;
}
