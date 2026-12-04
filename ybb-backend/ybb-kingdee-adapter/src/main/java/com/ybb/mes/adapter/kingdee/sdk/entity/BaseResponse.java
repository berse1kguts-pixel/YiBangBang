package com.ybb.mes.adapter.kingdee.sdk.entity;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 金蝶云 SDK 统一响应基类
 *
 * @param <T> 具体业务数据结构 (data)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BaseResponse<T> {

    /**
     * 响应业务码 (金蝶云 0 为成功，部分接口 200 为成功)
     */
    @JSONField(name = "errcode")
    private Integer errCode;

    /**
     * 部分接口返回的 code
     */
    @JSONField(name = "code")
    private Integer code;

    /**
     * 状态说明 / 错误信息
     */
    @JSONField(name = "description")
    private String description;

    /**
     * 部分接口返回的 msg
     */
    @JSONField(name = "msg")
    private String msg;

    /**
     * 业务数据体
     */
    @JSONField(name = "data")
    private T data;

    /**
     * 快速判断请求是否成功
     */
    public boolean isSuccess() {
        if (errCode != null) {
            return errCode == 0 || errCode == 200;
        }
        if (code != null) {
            return code == 0 || code == 200;
        }
        if ("success".equalsIgnoreCase(description) || "success".equalsIgnoreCase(msg)) {
            return true;
        }
        return data != null;
    }

    /**
     * 获取非成功的错误描述
     */
    public String getErrorDescription() {
        if (description != null && !description.isBlank() && !"success".equalsIgnoreCase(description)) {
            return description;
        }
        if (msg != null && !msg.isBlank() && !"success".equalsIgnoreCase(msg)) {
            return msg;
        }
        return "未知错误(errcode=" + errCode + ", code=" + code + ")";
    }
}
