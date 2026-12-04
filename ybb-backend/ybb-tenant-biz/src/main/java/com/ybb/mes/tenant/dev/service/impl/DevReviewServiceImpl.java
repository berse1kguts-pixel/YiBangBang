package com.ybb.mes.tenant.dev.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.auth.LoginUser;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.tenant.dev.mapper.DevDesignReviewMapper;
import com.ybb.mes.tenant.dev.mapper.DevProductDevelopmentMapper;
import com.ybb.mes.tenant.dev.model.dto.DevReviewSubmitReq;
import com.ybb.mes.tenant.dev.model.entity.DevDesignReview;
import com.ybb.mes.tenant.dev.model.entity.DevProductDevelopment;
import com.ybb.mes.tenant.dev.service.DevProjectService;
import com.ybb.mes.tenant.dev.service.DevReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DevReviewServiceImpl implements DevReviewService {

    private final DevProductDevelopmentMapper projectMapper;
    private final DevDesignReviewMapper reviewMapper;
    private final DevProjectService projectService;

    @Override
    public PageResult<DevProductDevelopment> pendingPage(long current, long size,
                                                         String developWave, String keyword) {
        IPage<DevProductDevelopment> page = projectMapper.selectPendingPage(
                new Page<>(current, size), AuthContext.tenantId(), developWave, keyword);
        return PageResult.of(page);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(DevReviewSubmitReq req) {
        String status = StrUtil.nullToEmpty(req.getReviewStatus()).trim().toUpperCase();
        if (!DevProductDevelopment.REVIEW_APPROVED.equals(status)
                && !DevProductDevelopment.REVIEW_REJECTED.equals(status)) {
            throw new BizException("评审结果只能为 APPROVED 或 REJECTED");
        }
        DevProductDevelopment project = projectService.require(req.getProjectId());
        if (!DevProductDevelopment.REVIEW_PENDING.equals(project.getReviewStatus())) {
            throw new BizException("当前项目不在待审状态，无法提交审版结论");
        }

        LoginUser user = AuthContext.get();
        DevDesignReview record = new DevDesignReview();
        record.setTenantId(AuthContext.tenantId());
        record.setProductDevelopmentId(project.getId());
        record.setReviewStatus(status);
        record.setReviewRemark(req.getReviewRemark());
        record.setReviewerId(user == null || user.getUserId() == null ? null : String.valueOf(user.getUserId()));
        record.setReviewerName(ResolveReviewer.name(user));
        record.setReviewTime(LocalDateTime.now());
        record.setCreatedTime(LocalDateTime.now());
        reviewMapper.insert(record);

        DevProductDevelopment upd = new DevProductDevelopment();
        upd.setId(project.getId());
        upd.setReviewStatus(status);
        upd.setUpdatedTime(LocalDateTime.now());
        projectMapper.updateById(upd);
    }

    @Override
    public List<DevDesignReview> records(Long projectId) {
        projectService.require(projectId);
        return reviewMapper.selectList(Wrappers.<DevDesignReview>lambdaQuery()
                .eq(DevDesignReview::getTenantId, AuthContext.tenantId())
                .eq(DevDesignReview::getProductDevelopmentId, projectId)
                .orderByDesc(DevDesignReview::getCreatedTime)
                .orderByDesc(DevDesignReview::getId));
    }

    /** 评审人姓名兜底，避免 reviewer_name NOT NULL 约束报错 */
    private static final class ResolveReviewer {
        private static String name(LoginUser user) {
            if (user == null) {
                return "系统管理员";
            }
            if (StrUtil.isNotBlank(user.getRealName())) {
                return user.getRealName();
            }
            return StrUtil.isNotBlank(user.getUsername()) ? user.getUsername() : "系统管理员";
        }
    }
}
