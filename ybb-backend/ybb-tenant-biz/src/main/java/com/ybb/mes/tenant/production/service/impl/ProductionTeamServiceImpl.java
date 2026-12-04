package com.ybb.mes.tenant.production.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.common.auth.AuthContext;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.system.entity.SysDept;
import com.ybb.mes.common.system.entity.SysUser;
import com.ybb.mes.common.system.mapper.SysDeptMapper;
import com.ybb.mes.common.system.mapper.SysUserMapper;
import com.ybb.mes.tenant.production.mapper.ProductionTeamMapper;
import com.ybb.mes.tenant.production.mapper.ProductionTeamMemberMapper;
import com.ybb.mes.tenant.production.model.dto.ProductionTeamSaveReq;
import com.ybb.mes.tenant.production.model.entity.ProductionTeam;
import com.ybb.mes.tenant.production.model.entity.ProductionTeamMember;
import com.ybb.mes.tenant.production.model.vo.ProductionTeamEmployeeVO;
import com.ybb.mes.tenant.production.model.vo.ProductionTeamVO;
import com.ybb.mes.tenant.production.service.ProductionTeamService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductionTeamServiceImpl implements ProductionTeamService {

    private static final Set<String> PROCESS_CODES =
            Set.of("CUTTING", "SEWING", "IRONING", "PACKING", "QUALITY", "WAREHOUSE", "OTHER");
    private static final Set<String> STATUS_CODES = Set.of("ENABLED", "DISABLED");

    private final ProductionTeamMapper teamMapper;
    private final ProductionTeamMemberMapper memberMapper;
    private final SysUserMapper sysUserMapper;
    private final SysDeptMapper sysDeptMapper;

    @Override
    public PageResult<ProductionTeamVO> page(long current, long size, String keyword, String processCode,
                                             String status) {
        String tenantId = AuthContext.tenantId();
        IPage<ProductionTeam> page = teamMapper.selectPage(new Page<>(current, size),
                Wrappers.<ProductionTeam>lambdaQuery()
                        .eq(ProductionTeam::getTenantId, tenantId)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(ProductionTeam::getTeamCode, keyword)
                                .or().like(ProductionTeam::getTeamName, keyword)
                                .or().like(ProductionTeam::getLeaderName, keyword))
                        .apply(StrUtil.isNotBlank(processCode), "FIND_IN_SET({0}, process_codes)", processCode)
                        .eq(StrUtil.isNotBlank(status), ProductionTeam::getStatus, status)
                        .orderByDesc(ProductionTeam::getId));

        List<ProductionTeamVO> records = page.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        if (!records.isEmpty()) {
            List<Long> teamIds = records.stream().map(ProductionTeamVO::getId).collect(Collectors.toList());
            List<ProductionTeamMember> members = memberMapper.selectList(Wrappers.<ProductionTeamMember>lambdaQuery()
                    .eq(ProductionTeamMember::getTenantId, tenantId)
                    .in(ProductionTeamMember::getTeamId, teamIds));
            Map<Long, Long> countMap = members.stream()
                    .collect(Collectors.groupingBy(ProductionTeamMember::getTeamId, Collectors.counting()));
            records.forEach(vo -> vo.setMemberCount(countMap.getOrDefault(vo.getId(), 0L).intValue()));
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public PageResult<ProductionTeamEmployeeVO> employeePage(long current, long size, String keyword) {
        String tenantId = AuthContext.tenantId();
        IPage<SysUser> page = sysUserMapper.selectPage(new Page<>(current, size),
                Wrappers.<SysUser>lambdaQuery()
                        .eq(SysUser::getTenantId, tenantId)
                        .eq(SysUser::getStatus, 1)
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(SysUser::getUsername, keyword)
                                .or().like(SysUser::getRealName, keyword)
                                .or().like(SysUser::getPhone, keyword))
                        .orderByAsc(SysUser::getId));
        Map<Long, String> deptNames = deptNameMap(tenantId, page.getRecords());
        List<ProductionTeamEmployeeVO> records = page.getRecords().stream().map(user -> {
            ProductionTeamEmployeeVO vo = new ProductionTeamEmployeeVO();
            vo.setId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setRealName(user.getRealName());
            vo.setPhone(user.getPhone());
            vo.setDeptName(user.getDeptId() == null ? null : deptNames.get(user.getDeptId()));
            return vo;
        }).collect(Collectors.toList());
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public ProductionTeamVO detail(Long id) {
        String tenantId = AuthContext.tenantId();
        ProductionTeam team = requireTeam(tenantId, id);
        ProductionTeamVO vo = toVO(team);
        List<ProductionTeamMember> members = memberMapper.selectList(Wrappers.<ProductionTeamMember>lambdaQuery()
                .eq(ProductionTeamMember::getTenantId, tenantId)
                .eq(ProductionTeamMember::getTeamId, id)
                .orderByDesc(ProductionTeamMember::getIsLeader)
                .orderByAsc(ProductionTeamMember::getId));
        vo.setMembers(members);
        vo.setMemberCount(members.size());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(ProductionTeamSaveReq req) {
        String tenantId = AuthContext.tenantId();
        validateCode(tenantId, req.getTeamCode(), null);
        validateProcessCodes(req.getProcessCodes());

        Map<Long, SysUser> users = resolveUsers(tenantId, req);
        ProductionTeam team = new ProductionTeam();
        team.setTenantId(tenantId);
        apply(team, req, users);
        teamMapper.insert(team);
        saveMembers(tenantId, team.getId(), req, users);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ProductionTeamSaveReq req) {
        String tenantId = AuthContext.tenantId();
        ProductionTeam team = requireTeam(tenantId, id);
        validateCode(tenantId, req.getTeamCode(), id);
        validateProcessCodes(req.getProcessCodes());

        Map<Long, SysUser> users = resolveUsers(tenantId, req);
        apply(team, req, users);
        teamMapper.updateById(team);

        memberMapper.delete(Wrappers.<ProductionTeamMember>lambdaQuery()
                .eq(ProductionTeamMember::getTenantId, tenantId)
                .eq(ProductionTeamMember::getTeamId, id));
        saveMembers(tenantId, id, req, users);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        String tenantId = AuthContext.tenantId();
        requireTeam(tenantId, id);
        memberMapper.delete(Wrappers.<ProductionTeamMember>lambdaQuery()
                .eq(ProductionTeamMember::getTenantId, tenantId)
                .eq(ProductionTeamMember::getTeamId, id));
        teamMapper.deleteById(id);
    }

    private void apply(ProductionTeam team, ProductionTeamSaveReq req, Map<Long, SysUser> users) {
        SysUser leader = users.get(req.getLeaderId());
        team.setTeamCode(req.getTeamCode().trim());
        team.setTeamName(req.getTeamName().trim());
        team.setWorkshop(StrUtil.emptyToNull(req.getWorkshop()));
        team.setProcessCodes(String.join(",", new LinkedHashSet<>(req.getProcessCodes())));
        team.setLeaderId(leader.getId());
        team.setLeaderName(StrUtil.blankToDefault(leader.getRealName(), leader.getUsername()));
        team.setStatus(StrUtil.blankToDefault(req.getStatus(), "ENABLED"));
        if (!STATUS_CODES.contains(team.getStatus())) {
            throw new BizException("班组状态不正确");
        }
        team.setRemark(StrUtil.emptyToNull(req.getRemark()));
    }

    private void saveMembers(String tenantId, Long teamId, ProductionTeamSaveReq req, Map<Long, SysUser> users) {
        Set<Long> memberIds = new LinkedHashSet<>(req.getMemberIds());
        memberIds.add(req.getLeaderId());
        Map<Long, String> deptNames = deptNameMap(tenantId, List.copyOf(users.values()));
        for (Long userId : memberIds) {
            SysUser user = users.get(userId);
            ProductionTeamMember member = new ProductionTeamMember();
            member.setTenantId(tenantId);
            member.setTeamId(teamId);
            member.setUserId(userId);
            member.setUserName(StrUtil.blankToDefault(user.getRealName(), user.getUsername()));
            member.setLoginAccount(user.getUsername());
            member.setDeptName(user.getDeptId() == null ? null : deptNames.get(user.getDeptId()));
            member.setPhone(user.getPhone());
            member.setIsLeader(userId.equals(req.getLeaderId()) ? 1 : 0);
            memberMapper.insert(member);
        }
    }

    private Map<Long, String> deptNameMap(String tenantId, List<SysUser> users) {
        Set<Long> deptIds = users.stream()
                .map(SysUser::getDeptId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (deptIds.isEmpty()) {
            return Map.of();
        }
        List<SysDept> depts = sysDeptMapper.selectList(Wrappers.<SysDept>lambdaQuery()
                .eq(SysDept::getTenantId, tenantId)
                .in(SysDept::getId, deptIds));
        return depts.stream().collect(Collectors.toMap(SysDept::getId, SysDept::getDeptName));
    }

    /** 校验并加载班组长与成员，班组长自动纳入成员列表 */
    private Map<Long, SysUser> resolveUsers(String tenantId, ProductionTeamSaveReq req) {
        Set<Long> ids = new LinkedHashSet<>(req.getMemberIds());
        ids.add(req.getLeaderId());
        List<SysUser> users = sysUserMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getTenantId, tenantId)
                .in(SysUser::getId, ids));
        Map<Long, SysUser> userMap = users.stream()
                .collect(Collectors.toMap(SysUser::getId, user -> user));
        if (userMap.size() != ids.size()) {
            throw new BizException("班组成员或班组长不存在");
        }
        boolean hasDisabled = users.stream()
                .anyMatch(user -> !Integer.valueOf(1).equals(user.getStatus()));
        if (hasDisabled) {
            throw new BizException("班组成员包含已停用用户");
        }
        return userMap;
    }

    private void validateProcessCodes(List<String> processCodes) {
        if (processCodes == null || processCodes.isEmpty() || !PROCESS_CODES.containsAll(processCodes)) {
            throw new BizException("班组职责不正确");
        }
    }

    private ProductionTeamVO toVO(ProductionTeam team) {
        ProductionTeamVO vo = new ProductionTeamVO();
        vo.setId(team.getId());
        vo.setTeamCode(team.getTeamCode());
        vo.setTeamName(team.getTeamName());
        vo.setWorkshop(team.getWorkshop());
        vo.setProcessCodes(StrUtil.isBlank(team.getProcessCodes())
                ? List.of()
                : Arrays.stream(team.getProcessCodes().split(","))
                        .filter(StrUtil::isNotBlank)
                        .collect(Collectors.toList()));
        vo.setLeaderId(team.getLeaderId());
        vo.setLeaderName(team.getLeaderName());
        vo.setStatus(team.getStatus());
        vo.setRemark(team.getRemark());
        vo.setCreatedTime(team.getCreatedTime());
        return vo;
    }

    private ProductionTeam requireTeam(String tenantId, Long id) {
        ProductionTeam team = teamMapper.selectById(id);
        if (team == null || !tenantId.equals(team.getTenantId())) {
            throw new BizException("班组不存在");
        }
        return team;
    }

    private void validateCode(String tenantId, String teamCode, Long selfId) {
        Long count = teamMapper.selectCount(Wrappers.<ProductionTeam>lambdaQuery()
                .eq(ProductionTeam::getTenantId, tenantId)
                .eq(ProductionTeam::getTeamCode, teamCode.trim())
                .ne(selfId != null, ProductionTeam::getId, selfId));
        if (count != null && count > 0) {
            throw new BizException("班组编码已存在");
        }
    }
}
