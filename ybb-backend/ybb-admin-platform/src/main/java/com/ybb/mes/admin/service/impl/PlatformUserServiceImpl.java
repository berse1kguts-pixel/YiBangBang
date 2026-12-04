package com.ybb.mes.admin.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.admin.model.dto.PlatformUserSaveReq;
import com.ybb.mes.admin.model.vo.PlatformUserVO;
import com.ybb.mes.admin.service.PlatformUserService;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.system.entity.SysPlatformUser;
import com.ybb.mes.common.system.mapper.SysPlatformUserMapper;
import com.ybb.mes.common.util.PasswordUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlatformUserServiceImpl implements PlatformUserService {

    private static final String DEFAULT_PASSWORD = "123456";

    private final SysPlatformUserMapper platformUserMapper;

    @Override
    public PageResult<PlatformUserVO> page(long current, long size, String keyword, Integer status) {
        IPage<SysPlatformUser> page = platformUserMapper.selectPage(new Page<>(current, size),
                Wrappers.<SysPlatformUser>lambdaQuery()
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(SysPlatformUser::getUsername, keyword)
                                .or().like(SysPlatformUser::getRealName, keyword))
                        .eq(status != null, SysPlatformUser::getStatus, status)
                        .orderByAsc(SysPlatformUser::getId));
        List<PlatformUserVO> records = page.getRecords().stream().map(this::toVO).toList();
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public void create(PlatformUserSaveReq req) {
        Long count = platformUserMapper.selectCount(Wrappers.<SysPlatformUser>lambdaQuery()
                .eq(SysPlatformUser::getUsername, req.getUsername()));
        if (count != null && count > 0) {
            throw new BizException("账号已存在");
        }
        SysPlatformUser user = new SysPlatformUser();
        user.setUsername(req.getUsername());
        user.setRealName(req.getRealName());
        user.setPhone(req.getPhone());
        user.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        user.setIsSuper(0);
        user.setPassword(PasswordUtil.encode(StrUtil.isBlank(req.getPassword()) ? DEFAULT_PASSWORD : req.getPassword()));
        platformUserMapper.insert(user);
    }

    @Override
    public void update(Long id, PlatformUserSaveReq req) {
        SysPlatformUser user = requireUser(id);
        user.setRealName(req.getRealName());
        user.setPhone(req.getPhone());
        if (req.getStatus() != null) {
            if (isSuper(user) && req.getStatus() == 0) {
                throw new BizException("超级管理员不可停用");
            }
            user.setStatus(req.getStatus());
        }
        platformUserMapper.updateById(user);
    }

    @Override
    public void resetPassword(Long id, String password) {
        SysPlatformUser user = requireUser(id);
        user.setPassword(PasswordUtil.encode(password));
        platformUserMapper.updateById(user);
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        SysPlatformUser user = requireUser(id);
        if (status == 0) {
            if (isSuper(user)) {
                throw new BizException("超级管理员不可停用");
            }
            if (id.equals(AuthContext.require().getUserId())) {
                throw new BizException("不能停用当前登录账号");
            }
        }
        user.setStatus(status);
        platformUserMapper.updateById(user);
    }

    @Override
    public void delete(Long id) {
        SysPlatformUser user = requireUser(id);
        if (isSuper(user)) {
            throw new BizException("超级管理员不可删除");
        }
        if (id.equals(AuthContext.require().getUserId())) {
            throw new BizException("不能删除当前登录账号");
        }
        platformUserMapper.deleteById(id);
    }

    private SysPlatformUser requireUser(Long id) {
        SysPlatformUser user = platformUserMapper.selectById(id);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        return user;
    }

    private boolean isSuper(SysPlatformUser user) {
        return user.getIsSuper() != null && user.getIsSuper() == 1;
    }

    private PlatformUserVO toVO(SysPlatformUser user) {
        PlatformUserVO vo = new PlatformUserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setPhone(user.getPhone());
        vo.setStatus(user.getStatus());
        vo.setIsSuper(user.getIsSuper());
        vo.setCreatedTime(user.getCreatedTime());
        return vo;
    }
}
