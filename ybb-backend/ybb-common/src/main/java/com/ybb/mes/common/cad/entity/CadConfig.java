package com.ybb.mes.common.cad.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 租户 WebCAD 在线转码与预览配置 (cad_config)
 *
 * <p>与 {@code common/kingdee/entity/KdConfig} 同风格，admin（配置写入）与
 * tenant（功能调用）双端共用本实体；app_secret 以 AES 密文存储，对外不返回明文。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("cad_config")
public class CadConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 默认华为云 2D 转换网关 */
    public static final String DEFAULT_GATEWAY = "https://2dviewer.apistore.huaweicloud.com/openapi/v1";

    /** 密钥脱敏占位符：前端回传该值表示不修改历史密钥 */
    public static final String SECRET_PLACEHOLDER = "******";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 租户编号（业务编号，如 1001） */
    private String tenantId;

    /** WebCAD 服务接入 Key */
    private String appKey;

    /** WebCAD 授权密钥（AES 加密存储） */
    private String appSecret;

    /** API 网关地址 */
    private String gatewayUrl;

    /** 状态：1-启用 0-停用 */
    private Integer status;

    private String remark;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
