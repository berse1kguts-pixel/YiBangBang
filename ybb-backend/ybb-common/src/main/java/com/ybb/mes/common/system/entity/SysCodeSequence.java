package com.ybb.mes.common.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 业务编码规则与 CAS 乐观锁自增序列表
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_code_sequence")
public class SysCodeSequence implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 租户ID
     */
    private String tenantId;

    /**
     * 业务类型: QC_ITEM, PROCESS, ROUTING, QC_CHECK, MO, BUNDLE 等
     */
    private String bizType;

    /**
     * 编码前缀: 如 CUT_QC, SEW, ROUT, MO
     */
    private String prefix;

    /**
     * 当前序列值
     */
    private Long currentSeq;

    /**
     * 序列号补齐位数(默认3位: 001)
     */
    private Integer seqLength;

    /**
     * 日期格式(如 yyyyMMdd，留空表示不带日期)
     */
    private String datePattern;

    /**
     * 当前日期分段标记(按日重置时使用)
     */
    private String currentDateStr;

    /**
     * CAS 乐观锁版本号
     */
    @Version
    private Long version;

    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;
}
