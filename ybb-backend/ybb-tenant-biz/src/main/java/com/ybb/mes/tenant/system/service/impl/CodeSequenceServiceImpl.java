package com.ybb.mes.tenant.system.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ybb.mes.common.constant.CodeConstants;
import com.ybb.mes.common.system.entity.SysCodeSequence;
import com.ybb.mes.tenant.system.mapper.SysCodeSequenceMapper;
import com.ybb.mes.tenant.system.service.CodeSequenceService;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@RequiredArgsConstructor
public class CodeSequenceServiceImpl implements CodeSequenceService {

    private final SysCodeSequenceMapper sequenceMapper;

    private static final int MAX_CAS_RETRIES = 12;

    @Override
    public String nextCode(String tenantId, String bizType, String prefix) {
        return nextCode(tenantId, bizType, prefix, 3);
    }

    @Override
    public String nextCode(String bizType, String prefix) {
        return nextCode(AuthContext.tenantId(), bizType, prefix, 3);
    }

    @Override
    public String nextCode(String tenantId, String bizType, String prefix, int seqLength) {
        return generateByCas(tenantId, bizType, prefix, null, seqLength);
    }

    @Override
    public String nextDateCode(String tenantId, String bizType, String prefix, String datePattern, int seqLength) {
        return generateByCas(tenantId, bizType, prefix, datePattern, seqLength);
    }

    private String generateByCas(String tenantId, String bizType, String prefix, String datePattern, int seqLength) {
        if (StrUtil.isBlank(tenantId)) {
            tenantId = "default";
        }
        if (StrUtil.isBlank(bizType)) {
            bizType = CodeConstants.DEFAULT_BIZ_TYPE;
        }
        if (StrUtil.isBlank(prefix)) {
            prefix = CodeConstants.DEFAULT_PREFIX;
        }
        prefix = prefix.trim().toUpperCase();
        bizType = bizType.trim().toUpperCase();
        int padding = seqLength > 0 ? seqLength : 3;

        for (int attempt = 1; attempt <= MAX_CAS_RETRIES; attempt++) {
            SysCodeSequence seq = sequenceMapper.selectOne(Wrappers.<SysCodeSequence>lambdaQuery()
                    .eq(SysCodeSequence::getTenantId, tenantId)
                    .eq(SysCodeSequence::getBizType, bizType)
                    .eq(SysCodeSequence::getPrefix, prefix));

            if (seq == null) {
                // 安全初始化插入
                try {
                    SysCodeSequence init = SysCodeSequence.builder()
                            .tenantId(tenantId)
                            .bizType(bizType)
                            .prefix(prefix)
                            .currentSeq(0L)
                            .seqLength(padding)
                            .datePattern(datePattern)
                            .version(0L)
                            .build();
                    sequenceMapper.insert(init);
                } catch (DuplicateKeyException e) {
                    // 并发插入冲突，重试进入下一次 select
                    continue;
                }
                // 插入后立即重新查询
                seq = sequenceMapper.selectOne(Wrappers.<SysCodeSequence>lambdaQuery()
                        .eq(SysCodeSequence::getTenantId, tenantId)
                        .eq(SysCodeSequence::getBizType, bizType)
                        .eq(SysCodeSequence::getPrefix, prefix));
                if (seq == null) continue;
            }

            // 计算目标序号
            long nextVal;
            String todayStr = null;
            if (StrUtil.isNotBlank(datePattern)) {
                todayStr = LocalDate.now().format(DateTimeFormatter.ofPattern(datePattern));
                if (!todayStr.equals(seq.getCurrentDateStr())) {
                    // 跨天重置序号
                    nextVal = 1L;
                } else {
                    nextVal = seq.getCurrentSeq() + 1L;
                }
            } else {
                nextVal = seq.getCurrentSeq() + 1L;
            }

            // 执行 CAS 乐观锁原子更新
            int updated = sequenceMapper.casUpdateSeq(seq.getId(), nextVal, todayStr, seq.getVersion());
            if (updated == 1) {
                // CAS 成功，拼装返回
                StringBuilder sb = new StringBuilder(prefix);
                if (!prefix.endsWith("_")) {
                    sb.append("_");
                }
                if (StrUtil.isNotBlank(todayStr)) {
                    sb.append(todayStr);
                }
                sb.append(String.format("%0" + padding + "d", nextVal));
                return sb.toString();
            }

            // CAS 冲突，自旋微秒级退避重试
            try {
                Thread.sleep(5 + (long) (Math.random() * 10));
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }

        log.error("CAS发号失败，超出最大重试次数: tenantId={}, bizType={}, prefix={}", tenantId, bizType, prefix);
        throw new BizException("生成业务编码繁忙，请稍后重试");
    }
}
