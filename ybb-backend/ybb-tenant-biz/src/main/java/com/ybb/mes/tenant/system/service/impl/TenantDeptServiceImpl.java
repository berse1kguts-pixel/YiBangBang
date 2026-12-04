package com.ybb.mes.tenant.system.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.system.TreeUtil;
import com.ybb.mes.common.system.entity.SysDept;
import com.ybb.mes.common.system.entity.SysUser;
import com.ybb.mes.common.system.mapper.SysDeptMapper;
import com.ybb.mes.common.system.mapper.SysUserMapper;
import com.ybb.mes.tenant.system.model.dto.TenantDeptSaveReq;
import com.ybb.mes.tenant.system.service.TenantDeptService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TenantDeptServiceImpl implements TenantDeptService {

    private final SysDeptMapper deptMapper;
    private final SysUserMapper userMapper;

    @Override
    public List<SysDept> tree() {
        List<SysDept> depts = deptMapper.selectList(Wrappers.<SysDept>lambdaQuery()
                .eq(SysDept::getTenantId, AuthContext.tenantId())
                .orderByAsc(SysDept::getSortNo)
                .orderByAsc(SysDept::getId));
        return TreeUtil.buildDeptTree(depts);
    }

    @Override
    public void create(TenantDeptSaveReq req) {
        String tenantId = AuthContext.tenantId();
        validateParent(tenantId, req.getParentId(), null);

        SysDept dept = new SysDept();
        dept.setTenantId(tenantId);
        apply(dept, req);
        deptMapper.insert(dept);
    }

    @Override
    public void update(Long id, TenantDeptSaveReq req) {
        String tenantId = AuthContext.tenantId();
        SysDept dept = requireDept(tenantId, id);
        validateParent(tenantId, req.getParentId(), id);
        apply(dept, req);
        deptMapper.updateById(dept);
    }

    @Override
    public void delete(Long id) {
        String tenantId = AuthContext.tenantId();
        requireDept(tenantId, id);

        Long children = deptMapper.selectCount(Wrappers.<SysDept>lambdaQuery()
                .eq(SysDept::getTenantId, tenantId)
                .eq(SysDept::getParentId, id));
        if (children != null && children > 0) {
            throw new BizException("请先删除下级部门");
        }
        Long users = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getTenantId, tenantId)
                .eq(SysUser::getDeptId, id));
        if (users != null && users > 0) {
            throw new BizException("该部门下仍有用户，无法删除");
        }
        deptMapper.deleteById(id);
    }

    private void apply(SysDept dept, TenantDeptSaveReq req) {
        dept.setParentId(req.getParentId() == null ? 0L : req.getParentId());
        dept.setDeptName(req.getDeptName());
        dept.setLeader(req.getLeader());
        dept.setPhone(req.getPhone());
        dept.setSortNo(req.getSortNo() == null ? 0 : req.getSortNo());
        dept.setStatus(req.getStatus() == null ? 1 : req.getStatus());
    }

    private SysDept requireDept(String tenantId, Long id) {
        SysDept dept = deptMapper.selectById(id);
        if (dept == null || !tenantId.equals(dept.getTenantId())) {
            throw new BizException("部门不存在");
        }
        return dept;
    }

    private void validateParent(String tenantId, Long parentId, Long selfId) {
        if (parentId == null || parentId == 0L) {
            return;
        }
        if (selfId != null && parentId.equals(selfId)) {
            throw new BizException("上级部门不能选择自身");
        }
        SysDept parent = requireDept(tenantId, parentId);
        if (selfId == null) {
            return;
        }
        Long cursor = parent.getId();
        int guard = 0;
        while (cursor != null && cursor != 0L && guard++ < 50) {
            if (cursor.equals(selfId)) {
                throw new BizException("上级部门不能选择自身子级");
            }
            SysDept node = deptMapper.selectById(cursor);
            cursor = node == null ? 0L : node.getParentId();
        }
    }

    @Override
    public List<Map<String, Object>> getQcInspectors() {
        String tenantId = AuthContext.tenantId();
        List<SysDept> allDepts = deptMapper.selectList(Wrappers.<SysDept>lambdaQuery()
                .eq(SysDept::getTenantId, tenantId)
                .eq(SysDept::getStatus, 1)
                .orderByAsc(SysDept::getSortNo));

        List<SysDept> qcDepts = allDepts.stream()
                .filter(d -> d.getDeptName() != null && (
                        d.getDeptName().contains("质检") ||
                        d.getDeptName().contains("品控") ||
                        d.getDeptName().contains("品质") ||
                        d.getDeptName().contains("质量") ||
                        d.getDeptName().toUpperCase().contains("QC")
                ))
                .toList();

        List<Map<String, Object>> list = new ArrayList<>();
        Map<Long, String> deptMap = allDepts.stream()
                .collect(Collectors.toMap(SysDept::getId, SysDept::getDeptName, (a, b) -> a));

        if (!qcDepts.isEmpty()) {
            List<Long> qcDeptIds = qcDepts.stream().map(SysDept::getId).toList();
            List<SysUser> qcUsers = userMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                    .eq(SysUser::getTenantId, tenantId)
                    .in(SysUser::getDeptId, qcDeptIds)
                    .eq(SysUser::getStatus, 1));

            for (SysUser u : qcUsers) {
                Map<String, Object> map = new HashMap<>();
                map.put("userId", u.getId());
                map.put("deptId", u.getDeptId());
                String deptName = deptMap.getOrDefault(u.getDeptId(), "质量管理部");
                map.put("deptName", deptName);
                map.put("realName", u.getRealName());
                map.put("username", u.getUsername());
                String jobNo = "QC-" + String.format("%02d", u.getId());
                map.put("jobNo", jobNo);
                String post = deptName.contains("组") ? deptName.replace("组", "") + "质检员" : "专职质检员";
                map.put("post", post);
                map.put("displayText", String.format("%s (%s · %s)", u.getRealName(), jobNo, post));
                list.add(map);
            }
        }

        // 没有质检部门人员时返回空列表，前端自行提示"请先在部门管理中配置质检人员"
        return list;
    }
}
