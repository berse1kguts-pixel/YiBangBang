package com.ybb.mes.tenant.equipment.hanger.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 租户吊挂数采配置
 */
@Data
@TableName("hanger_config")
public class HangerConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 吊挂厂商代码: SRS(圣瑞斯), JACK(杰克), TGT(特高特), TESHG(特盛), OTHER(其他) */
    private String hangerBrand;

    /** 吊挂品牌名称 */
    private String brandName;

    /** 产线/线别名称，如 1号吊挂线 */
    private String lineName;

    /** 数采推送鉴权Token */
    private String authToken;

    /** 对接方式: HTTP_PUSH-数采主动推送, DB_PULL-局域网中间库, API_PULL-局域网API */
    private String connType;

    /** 扩展连接配置JSON */
    private String configParams;

    /** 是否启用: 1-启用 0-停用 */
    private Integer isEnabled;

    private String remark;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
