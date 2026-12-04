package com.ybb.mes.tenant.integration.webcad.sdk.dto;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 转码任务业务数据（提交任务的 bizData 只含 requestId；查询结果的 bizData 含完整结果）。
 *
 * <p>见接口手册 2.11：status 0 未开始 / 1 执行中 / 2 已完成；resultCode 0 成功。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CadConvertData {

    /** 任务唯一 id，用于轮询任务结果 */
    @JSONField(name = "requestId")
    private String requestId;

    /** 任务类型，如 MAKEOCF */
    @JSONField(name = "taskType")
    private String taskType;

    /** 任务状态：0 未开始 / 1 执行中 / 2 已完成 */
    @JSONField(name = "status")
    private Integer status;

    /** 任务结果码：0 成功，其他失败 */
    @JSONField(name = "resultCode")
    private Integer resultCode;

    /** 任务结果说明 */
    @JSONField(name = "resultMsg")
    private String resultMsg;

    /** 生成的 OCF 预览地址 */
    @JSONField(name = "ocfUrl")
    private String ocfUrl;

    /** 生成的 OCF 文件名称 */
    @JSONField(name = "ocfName")
    private String ocfName;

    /** OCF 版本 */
    @JSONField(name = "version")
    private String version;

    /** 当前布局 */
    @JSONField(name = "layout")
    private String layout;

    /** 布局列表 */
    @JSONField(name = "layouts")
    private List<String> layouts;

    /** 取出可直接用于网页预览的 OCF 地址 */
    public String resolveOcfUrl() {
        return (ocfUrl == null || ocfUrl.isBlank()) ? null : ocfUrl;
    }
}
