package com.ybb.mes.admin.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.admin.service.SysSloganService;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.system.entity.SysSlogan;
import com.ybb.mes.common.system.mapper.SysSloganMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 工位端提示语管理实现（平台级全局）
 */
@Service
@RequiredArgsConstructor
public class SysSloganServiceImpl implements SysSloganService {

    private final SysSloganMapper sloganMapper;

    private static final String SCENE_WORKER = "WORKER_EXIT";
    private static final String SCENE_QC = "QC_EXIT";

    @Override
    public PageResult<SysSlogan> page(String scene, long page, long size) {
        com.baomidou.mybatisplus.core.metadata.IPage<SysSlogan> p = sloganMapper.selectPage(
                new Page<>(Math.max(page, 1), Math.max(size, 1)),
                Wrappers.<SysSlogan>lambdaQuery()
                        .eq(StrUtil.isNotBlank(scene), SysSlogan::getScene, scene)
                        .orderByAsc(SysSlogan::getScene)
                        .orderByAsc(SysSlogan::getSortNo)
                        .orderByAsc(SysSlogan::getId));
        return PageResult.of(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public SysSlogan save(SysSlogan req) {
        check(req);
        SysSlogan entity = new SysSlogan();
        entity.setTenantId("default");
        entity.setScene(req.getScene());
        entity.setContent(req.getContent().trim());
        entity.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        entity.setSortNo(req.getSortNo() == null ? 0 : req.getSortNo());
        sloganMapper.insert(entity);
        return entity;
    }

    @Override
    public void update(Long id, SysSlogan req) {
        check(req);
        SysSlogan entity = sloganMapper.selectById(id);
        if (entity == null) {
            throw new BizException("提示语不存在");
        }
        entity.setScene(req.getScene());
        entity.setContent(req.getContent().trim());
        if (req.getStatus() != null) {
            entity.setStatus(req.getStatus());
        }
        if (req.getSortNo() != null) {
            entity.setSortNo(req.getSortNo());
        }
        sloganMapper.updateById(entity);
    }

    @Override
    public void delete(Long id) {
        sloganMapper.deleteById(id);
    }

    private void check(SysSlogan req) {
        if (StrUtil.isBlank(req.getContent())) {
            throw new BizException("提示语内容不能为空");
        }
        if (req.getContent().length() > 100) {
            throw new BizException("提示语最多 100 个字");
        }
        if (!SCENE_WORKER.equals(req.getScene()) && !SCENE_QC.equals(req.getScene())) {
            throw new BizException("场景不正确");
        }
    }
}
