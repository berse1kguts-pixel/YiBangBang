package com.ybb.mes.tenant.system.service;

public interface CodeSequenceService {

    /**
     * 为指定租户、业务类型和前缀颁发下一个自增编码（默认3位流水号，如 CUT_QC_001）
     * 基于 CAS 乐观锁自旋保证单租户唯一
     */
    String nextCode(String tenantId, String bizType, String prefix);

    /**
     * 为当前会话租户颁发下一个自增编码
     */
    String nextCode(String bizType, String prefix);

    /**
     * 自定义位数颁发编码
     */
    String nextCode(String tenantId, String bizType, String prefix, int seqLength);

    /**
     * 带有日期格式分段并按日重置序号的编码（如 MO_20261117001）
     */
    String nextDateCode(String tenantId, String bizType, String prefix, String datePattern, int seqLength);
}
