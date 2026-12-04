package com.ybb.mes.tenant.productionline.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 产线（吊挂系统配置）
 */
@Data
@TableName("production_line")
public class ProductionLine implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tenantId;

    /** 产线编码，如 PL-01 */
    private String lineCode;

    /** 产线名称，如 缝制一线 */
    private String lineName;

    /** 吊挂品牌：INB-衣拿 SRJ-圣瑞思 TGT-特高特 JACK-杰克 OTHER-其他 */
    private String hangerBrand;

    /** 所属车间 */
    private String workshop;

    /** 产线负责人 */
    private String lineLeader;

    /** 通信协议：TCP-私有协议 HTTP-接口 SERIAL-串口 */
    private String protocol;

    /** 吊挂系统服务器地址（IP 或域名） */
    private String ipAddress;

    /** 端口 */
    private Integer port;

    /** 状态：ENABLED-启用 DISABLED-停用 */
    private String status;

    private String remark;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
