package com.ybb.mes.tenant.system.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.constant.MobileView;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.system.entity.SysDept;
import com.ybb.mes.common.system.entity.SysRole;
import com.ybb.mes.common.system.entity.SysUser;
import com.ybb.mes.common.system.entity.SysUserRole;
import com.ybb.mes.common.system.mapper.SysDeptMapper;
import com.ybb.mes.common.system.mapper.SysRoleMapper;
import com.ybb.mes.common.system.mapper.SysUserMapper;
import com.ybb.mes.common.system.mapper.SysUserRoleMapper;
import com.ybb.mes.common.util.PasswordUtil;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.tenant.system.model.dto.TenantUserSaveReq;
import com.ybb.mes.tenant.system.model.vo.TenantUserVO;
import com.ybb.mes.tenant.system.service.TenantUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TenantUserServiceImpl implements TenantUserService {

    private static final String DEFAULT_PASSWORD = "123456";

    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysDeptMapper deptMapper;

    @Override
    public PageResult<TenantUserVO> page(long current, long size, String keyword, Long deptId, Integer status) {
        String tenantId = AuthContext.tenantId();
        IPage<SysUser> page = userMapper.selectPage(new Page<>(current, size),
                Wrappers.<SysUser>lambdaQuery()
                        .eq(SysUser::getTenantId, tenantId)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(SysUser::getUsername, keyword)
                                .or().like(SysUser::getRealName, keyword))
                        .eq(deptId != null, SysUser::getDeptId, deptId)
                        .eq(status != null, SysUser::getStatus, status)
                        .orderByAsc(SysUser::getIsAdmin)
                        .orderByDesc(SysUser::getId));

        List<SysUser> users = page.getRecords();
        if (users.isEmpty()) {
            return PageResult.of(List.of(), page.getTotal(), page.getCurrent(), page.getSize());
        }

        List<Long> userIds = users.stream().map(SysUser::getId).toList();
        Set<Long> deptIds = users.stream().map(SysUser::getDeptId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> deptNameMap = deptIds.isEmpty() ? Map.of()
                : deptMapper.selectBatchIds(deptIds).stream()
                .collect(Collectors.toMap(SysDept::getId, SysDept::getDeptName));

        List<SysUserRole> links = userRoleMapper.selectList(Wrappers.<SysUserRole>lambdaQuery()
                .eq(SysUserRole::getTenantId, tenantId)
                .in(SysUserRole::getUserId, userIds));
        Set<Long> roleIds = links.stream().map(SysUserRole::getRoleId).collect(Collectors.toSet());
        Map<Long, SysRole> roleMap = roleIds.isEmpty() ? Map.of()
                : roleMapper.selectBatchIds(roleIds).stream()
                .collect(Collectors.toMap(SysRole::getId, role -> role));

        Map<Long, List<Long>> userRoleMap = new HashMap<>();
        for (SysUserRole link : links) {
            userRoleMap.computeIfAbsent(link.getUserId(), k -> new ArrayList<>()).add(link.getRoleId());
        }

        List<TenantUserVO> records = users.stream()
                .map(user -> toVO(user, deptNameMap, userRoleMap, roleMap))
                .toList();
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(TenantUserSaveReq req) {
        String tenantId = AuthContext.tenantId();
        Long exists = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getTenantId, tenantId)
                .eq(SysUser::getUsername, req.getUsername()));
        if (exists != null && exists > 0) {
            throw new BizException("账号已存在");
        }
        validateDept(tenantId, req.getDeptId());
        List<Long> roleIds = validateRoles(tenantId, req.getRoleIds());

        SysUser user = new SysUser();
        user.setTenantId(tenantId);
        user.setUsername(req.getUsername());
        user.setPassword(PasswordUtil.encode(StrUtil.isBlank(req.getPassword())
                ? DEFAULT_PASSWORD : req.getPassword()));
        user.setRealName(req.getRealName());
        user.setPhone(req.getPhone());
        user.setEmail(req.getEmail());
        user.setDeptId(req.getDeptId());
        user.setMobileView(StrUtil.blankToDefault(req.getMobileView(), MobileView.WORKER));
        user.setIsAdmin(0);
        user.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        userMapper.insert(user);

        saveUserRoles(tenantId, user.getId(), roleIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, TenantUserSaveReq req) {
        String tenantId = AuthContext.tenantId();
        SysUser user = requireUser(tenantId, id);
        if (isAdmin(user)) {
            throw new BizException("企业超管账号请在平台端维护");
        }
        validateDept(tenantId, req.getDeptId());
        List<Long> roleIds = validateRoles(tenantId, req.getRoleIds());

        user.setRealName(req.getRealName());
        user.setPhone(req.getPhone());
        user.setEmail(req.getEmail());
        user.setDeptId(req.getDeptId());
        if (StrUtil.isNotBlank(req.getMobileView())) {
            user.setMobileView(req.getMobileView());
        }
        if (req.getStatus() != null) {
            user.setStatus(req.getStatus());
        }
        userMapper.updateById(user);

        userRoleMapper.delete(Wrappers.<SysUserRole>lambdaQuery()
                .eq(SysUserRole::getTenantId, tenantId)
                .eq(SysUserRole::getUserId, id));
        saveUserRoles(tenantId, id, roleIds);
    }

    @Override
    public void resetPassword(Long id, String password) {
        String tenantId = AuthContext.tenantId();
        SysUser user = requireUser(tenantId, id);
        if (isAdmin(user)) {
            throw new BizException("企业超管密码请在平台端重置");
        }
        user.setPassword(PasswordUtil.encode(password));
        userMapper.updateById(user);
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        String tenantId = AuthContext.tenantId();
        SysUser user = requireUser(tenantId, id);
        if (isAdmin(user)) {
            throw new BizException("企业超管账号不可停用");
        }
        user.setStatus(status);
        userMapper.updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        String tenantId = AuthContext.tenantId();
        SysUser user = requireUser(tenantId, id);
        if (isAdmin(user)) {
            throw new BizException("企业超管账号不可删除");
        }
        userRoleMapper.delete(Wrappers.<SysUserRole>lambdaQuery()
                .eq(SysUserRole::getTenantId, tenantId)
                .eq(SysUserRole::getUserId, id));
        userMapper.deleteById(id);
    }

    private SysUser requireUser(String tenantId, Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null || !tenantId.equals(user.getTenantId())) {
            throw new BizException("用户不存在");
        }
        return user;
    }

    private boolean isAdmin(SysUser user) {
        return user.getIsAdmin() != null && user.getIsAdmin() == 1;
    }

    private void validateDept(String tenantId, Long deptId) {
        if (deptId == null) {
            return;
        }
        SysDept dept = deptMapper.selectById(deptId);
        if (dept == null || !tenantId.equals(dept.getTenantId())) {
            throw new BizException("所属部门不存在");
        }
    }

    private List<Long> validateRoles(String tenantId, List<Long> roleIds) {
        if (roleIds == null) {
            return List.of();
        }
        List<Long> ids = roleIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return ids;
        }
        Long count = roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getTenantId, tenantId)
                .in(SysRole::getId, ids));
        if (count == null || count != ids.size()) {
            throw new BizException("包含无效的角色");
        }
        return ids;
    }

    private void saveUserRoles(String tenantId, Long userId, List<Long> roleIds) {
        for (Long roleId : roleIds) {
            SysUserRole link = new SysUserRole();
            link.setTenantId(tenantId);
            link.setUserId(userId);
            link.setRoleId(roleId);
            userRoleMapper.insert(link);
        }
    }

    private TenantUserVO toVO(SysUser user, Map<Long, String> deptNameMap,
                              Map<Long, List<Long>> userRoleMap, Map<Long, SysRole> roleMap) {
        TenantUserVO vo = new TenantUserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setPhone(user.getPhone());
        vo.setEmail(user.getEmail());
        vo.setDeptId(user.getDeptId());
        vo.setDeptName(user.getDeptId() == null ? null : deptNameMap.get(user.getDeptId()));
        vo.setMobileView(user.getMobileView());
        vo.setIsAdmin(user.getIsAdmin());
        vo.setStatus(user.getStatus());
        vo.setCreatedTime(user.getCreatedTime());

        List<Long> roleIds = userRoleMap.getOrDefault(user.getId(), List.of());
        vo.setRoleIds(roleIds);
        vo.setRoleNames(roleIds.stream()
                .map(roleMap::get)
                .filter(Objects::nonNull)
                .map(SysRole::getRoleName)
                .toList());
        return vo;
    }
}
