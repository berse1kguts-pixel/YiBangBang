package com.ybb.mes.admin.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ybb.mes.admin.model.dto.TenantKingdeeConfigReq;
import com.ybb.mes.admin.model.dto.TenantSaveReq;
import com.ybb.mes.admin.model.vo.TenantKingdeeConfigVO;
import com.ybb.mes.admin.service.TenantManageService;
import com.ybb.mes.common.kingdee.entity.KdConfig;
import com.ybb.mes.common.kingdee.mapper.KdConfigMapper;
import com.ybb.mes.admin.kingdee.KingdeeAuthService;
import com.ybb.mes.admin.model.vo.KingdeeTestResult;
import com.ybb.mes.admin.model.vo.SyncAuthResult;
import com.ybb.mes.common.crypto.AesCrypto;
import com.ybb.mes.common.exception.BizException;
import com.ybb.mes.common.result.PageResult;
import com.ybb.mes.common.sync.SyncTaskFactory;
import com.ybb.mes.common.sync.entity.SysSyncTask;
import com.ybb.mes.common.sync.mapper.SysSyncTaskMapper;
import com.ybb.mes.common.system.TreeUtil;
import com.ybb.mes.common.system.entity.SysDept;
import com.ybb.mes.common.system.entity.SysMenu;
import com.ybb.mes.common.system.entity.SysRole;
import com.ybb.mes.common.system.entity.SysRoleMenu;
import com.ybb.mes.common.system.entity.SysTenant;
import com.ybb.mes.common.system.entity.SysTenantMenu;
import com.ybb.mes.common.system.entity.SysUser;
import com.ybb.mes.common.system.entity.SysUserRole;
import com.ybb.mes.common.system.mapper.SysDeptMapper;
import com.ybb.mes.common.system.mapper.SysMenuMapper;
import com.ybb.mes.common.system.mapper.SysRoleMapper;
import com.ybb.mes.common.system.mapper.SysRoleMenuMapper;
import com.ybb.mes.common.system.mapper.SysTenantMapper;
import com.ybb.mes.common.system.mapper.SysTenantMenuMapper;
import com.ybb.mes.common.system.mapper.SysUserMapper;
import com.ybb.mes.common.system.mapper.SysUserRoleMapper;
import com.ybb.mes.common.util.PasswordUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TenantManageServiceImpl implements TenantManageService {

    private static final String DEFAULT_PASSWORD = "123456";
    private static final String DEFAULT_KD_SERVER_URL = "https://api.kingdee.com";
    /** 租户编号基数，首个租户为 1001 */
    private static final int TENANT_ID_BASE = 1000;

    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 新租户默认部门：名称 + 图标 */
    private static final String[][] DEFAULT_DEPTS = {
            {"仓库", "📦"},
            {"裁剪车间", "✂️"},
            {"缝制车间", "🧵"},
            {"包装车间", "🎁"},
            {"质检部", "🔍"},
            {"包装部", "🏷️"}
    };

    private final SysTenantMapper tenantMapper;
    private final SysMenuMapper menuMapper;
    private final SysTenantMenuMapper tenantMenuMapper;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysDeptMapper deptMapper;
    private final SysSyncTaskMapper syncTaskMapper;
    private final KdConfigMapper kdConfigMapper;
    private final KingdeeAuthService kingdeeAuthService;
    private final AesCrypto aesCrypto;

    @Override
    public PageResult<SysTenant> page(long current, long size, String keyword, Integer status) {
        IPage<SysTenant> page = tenantMapper.selectPage(new Page<>(current, size),
                Wrappers.<SysTenant>lambdaQuery()
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(SysTenant::getTenantId, keyword)
                                .or().like(SysTenant::getTenantName, keyword))
                        .eq(status != null, SysTenant::getStatus, status)
                        .orderByDesc(SysTenant::getId));
        return PageResult.of(page);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(TenantSaveReq req) {
        String tenantId = nextTenantId();

        SysTenant tenant = new SysTenant();
        tenant.setTenantId(tenantId);
        tenant.setTenantName(req.getTenantName());
        tenant.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        tenant.setRemark(req.getRemark());
        tenantMapper.insert(tenant);

        // 默认创建超管账号 admin
        SysUser admin = new SysUser();
        admin.setTenantId(tenantId);
        admin.setUsername("admin");
        admin.setPassword(PasswordUtil.encode(StrUtil.isBlank(req.getAdminPassword())
                ? DEFAULT_PASSWORD : req.getAdminPassword()));
        admin.setRealName(req.getTenantName() + " 管理员");
        admin.setIsAdmin(1);
        admin.setStatus(1);
        userMapper.insert(admin);

        // 默认生成常用部门
        initDefaultDepts(tenantId);

        // 默认登记金蝶同步任务（商品档案、BOM 同步）
        for (SysSyncTask task : SyncTaskFactory.defaults(tenantId)) {
            syncTaskMapper.insert(task);
        }

        // 默认授予租户全部菜单
        List<SysMenu> menus = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .eq(SysMenu::getStatus, 1));
        for (SysMenu menu : menus) {
            SysTenantMenu tenantMenu = new SysTenantMenu();
            tenantMenu.setTenantId(tenantId);
            tenantMenu.setMenuId(menu.getId());
            tenantMenuMapper.insert(tenantMenu);
        }

        // 初始化金蝶配置模版（凭据待平台后续维护）
        KdConfig config = KdConfig.builder()
                .tenantId(tenantId)
                .serverUrl(DEFAULT_KD_SERVER_URL)
                .clientId("")
                .appKey("")
                .appSecret("")
                .signSecret("")
                .domain("")
                .outerInstanceId("")
                .accountId("")
                .accessToken("")
                .autoSyncAuth(1)
                .status(1)
                .remark("")
                .createdTime(LocalDateTime.now())
                .updatedTime(LocalDateTime.now())
                .build();
        kdConfigMapper.insert(config);
    }

    @Override
    public void update(Long id, TenantSaveReq req) {
        SysTenant tenant = requireTenant(id);
        tenant.setTenantName(req.getTenantName());
        tenant.setRemark(req.getRemark());
        if (req.getStatus() != null) {
            tenant.setStatus(req.getStatus());
        }
        tenantMapper.updateById(tenant);
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        SysTenant tenant = requireTenant(id);
        tenant.setStatus(status);
        tenantMapper.updateById(tenant);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        SysTenant tenant = requireTenant(id);
        String tenantId = tenant.getTenantId();

        userMapper.delete(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getTenantId, tenantId));
        userRoleMapper.delete(Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getTenantId, tenantId));
        roleMapper.delete(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getTenantId, tenantId));
        roleMenuMapper.delete(Wrappers.<SysRoleMenu>lambdaQuery().eq(SysRoleMenu::getTenantId, tenantId));
        deptMapper.delete(Wrappers.<SysDept>lambdaQuery().eq(SysDept::getTenantId, tenantId));
        tenantMenuMapper.delete(Wrappers.<SysTenantMenu>lambdaQuery().eq(SysTenantMenu::getTenantId, tenantId));
        syncTaskMapper.delete(Wrappers.<SysSyncTask>lambdaQuery().eq(SysSyncTask::getTenantId, tenantId));
        kdConfigMapper.delete(Wrappers.<KdConfig>lambdaQuery().eq(KdConfig::getTenantId, tenantId));
        tenantMapper.deleteById(id);
    }

    @Override
    public List<Long> getMenuIds(Long id) {
        SysTenant tenant = requireTenant(id);
        return tenantMenuMapper.selectList(Wrappers.<SysTenantMenu>lambdaQuery()
                        .eq(SysTenantMenu::getTenantId, tenant.getTenantId()))
                .stream().map(SysTenantMenu::getMenuId).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignMenus(Long id, List<Long> menuIds) {
        SysTenant tenant = requireTenant(id);
        List<Long> distinctIds = menuIds == null ? List.of()
                : menuIds.stream().filter(java.util.Objects::nonNull).distinct().toList();
        List<SysMenu> allMenus = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery());
        java.util.Map<Long, SysMenu> menuMap = allMenus.stream()
                .collect(java.util.stream.Collectors.toMap(SysMenu::getId, m -> m));
        if (!distinctIds.stream().allMatch(menuMap::containsKey)) {
            throw new BizException("包含无效的菜单");
        }

        // 自动补齐所选菜单的上级目录，保证侧边栏结构完整
        java.util.LinkedHashSet<Long> finalIds = new java.util.LinkedHashSet<>(distinctIds);
        for (Long menuId : distinctIds) {
            SysMenu current = menuMap.get(menuId);
            int guard = 0;
            while (current != null && current.getParentId() != null
                    && current.getParentId() != 0L && guard++ < 50) {
                finalIds.add(current.getParentId());
                current = menuMap.get(current.getParentId());
            }
        }

        tenantMenuMapper.delete(Wrappers.<SysTenantMenu>lambdaQuery()
                .eq(SysTenantMenu::getTenantId, tenant.getTenantId()));
        for (Long menuId : finalIds) {
            SysTenantMenu tenantMenu = new SysTenantMenu();
            tenantMenu.setTenantId(tenant.getTenantId());
            tenantMenu.setMenuId(menuId);
            tenantMenuMapper.insert(tenantMenu);
        }
    }

    @Override
    public List<SysMenu> menuTree() {
        List<SysMenu> menus = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .orderByAsc(SysMenu::getSortNo)
                .orderByAsc(SysMenu::getId));
        return TreeUtil.buildMenuTree(menus);
    }

    @Override
    public TenantKingdeeConfigVO getKingdeeConfig(Long id) {
        SysTenant tenant = requireTenant(id);
        KdConfig config = kdConfigMapper.selectOne(Wrappers.<KdConfig>lambdaQuery()
                .eq(KdConfig::getTenantId, tenant.getTenantId())
                .orderByDesc(KdConfig::getId)
                .last("LIMIT 1"));

        TenantKingdeeConfigVO vo = new TenantKingdeeConfigVO();
        if (config == null) {
            vo.setGatewayUrl(DEFAULT_KD_SERVER_URL);
            vo.setAutoSyncAuth(1);
            vo.setStatus(1);
            return vo;
        }
        vo.setClientId(config.getClientId());
        vo.setAppKey(config.getAppKey());
        // 已配置的密钥只返回占位符，前端提交占位符时后端保持原值
        vo.setAppSecret(StrUtil.isNotBlank(config.getAppSecret()) ? KingdeeAuthService.SECRET_PLACEHOLDER : "");
        vo.setSignSecret(StrUtil.isNotBlank(config.getSignSecret()) ? KingdeeAuthService.SECRET_PLACEHOLDER : "");
        vo.setGatewayUrl(config.getServerUrl());
        vo.setDomain(config.getDomain());
        vo.setOuterInstanceId(config.getOuterInstanceId());
        vo.setAccountId(config.getAccountId());
        vo.setSyncMode(StrUtil.blankToDefault(config.getSyncMode(), "AUTO"));
        vo.setLastWebhookTime(formatTime(config.getLastWebhookTime()));
        vo.setAutoSyncAuth(config.getAutoSyncAuth());
        vo.setStatus(config.getStatus());
        vo.setRemark(config.getRemark());
        vo.setLastSyncTime(formatTime(config.getLastSyncTime()));
        vo.setTokenExpireTime(formatTime(config.getTokenExpireTime()));
        return vo;
    }

    @Override
    public void saveKingdeeConfig(Long id, TenantKingdeeConfigReq req) {
        SysTenant tenant = requireTenant(id);
        KdConfig config = new KdConfig();
        config.setTenantId(tenant.getTenantId());
        config.setClientId(trim(req.getClientId()));
        config.setAppKey(trim(req.getAppKey()));
        config.setAppSecret(trim(req.getAppSecret()));
        config.setSignSecret(trim(req.getSignSecret()));
        config.setServerUrl(StrUtil.isBlank(req.getGatewayUrl()) ? DEFAULT_KD_SERVER_URL : req.getGatewayUrl().trim());
        config.setDomain(trim(req.getDomain()));
        config.setOuterInstanceId(trim(req.getOuterInstanceId()));
        config.setAccountId(trim(req.getAccountId()));
        config.setSyncMode(StrUtil.isNotBlank(req.getSyncMode()) ? req.getSyncMode().trim().toUpperCase() : "AUTO");
        config.setAutoSyncAuth(req.getAutoSyncAuth() == null ? 1 : req.getAutoSyncAuth());
        config.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        config.setRemark(trim(req.getRemark()));
        kingdeeAuthService.saveOrUpdate(config);
    }

    @Override
    public KingdeeTestResult testKingdeeConfig(Long id, TenantKingdeeConfigReq req) {
        SysTenant tenant = requireTenant(id);
        KdConfig config = kdConfigMapper.selectOne(Wrappers.<KdConfig>lambdaQuery()
                .eq(KdConfig::getTenantId, tenant.getTenantId())
                .orderByDesc(KdConfig::getId)
                .last("LIMIT 1"));

        KdConfig testConfig = new KdConfig();
        testConfig.setClientId(trim(req.getClientId()));
        testConfig.setAppKey(trim(req.getAppKey()));
        testConfig.setServerUrl(StrUtil.isBlank(req.getGatewayUrl()) ? DEFAULT_KD_SERVER_URL : req.getGatewayUrl().trim());
        String appSecret = trim(req.getAppSecret());
        String signSecret = trim(req.getSignSecret());
        // 表单未重新输入密钥时，用库中已保存的密钥测试
        if (config != null) {
            if (StrUtil.isBlank(appSecret) || KingdeeAuthService.SECRET_PLACEHOLDER.equals(appSecret)) {
                appSecret = config.getAppSecret();
            }
            if (StrUtil.isBlank(signSecret) || KingdeeAuthService.SECRET_PLACEHOLDER.equals(signSecret)) {
                signSecret = config.getSignSecret();
            }
        }
        testConfig.setAppSecret(decryptIfNeeded(appSecret));
        testConfig.setSignSecret(decryptIfNeeded(signSecret));
        return kingdeeAuthService.testConnection(testConfig);
    }

    @Override
    public SyncAuthResult syncKingdeeAuth(Long id) {
        SysTenant tenant = requireTenant(id);
        return kingdeeAuthService.syncAuthorization(tenant.getTenantId(), "manual");
    }

    private String decryptIfNeeded(String value) {
        return StrUtil.isBlank(value) ? "" : aesCrypto.decrypt(value);
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private String formatTime(LocalDateTime time) {
        return time == null ? "" : time.format(TIME_FORMATTER);
    }

    @Override
    public void resetAdminPassword(Long id, String password) {
        SysTenant tenant = requireTenant(id);
        SysUser admin = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getTenantId, tenant.getTenantId())
                .eq(SysUser::getIsAdmin, 1)
                .last("LIMIT 1"));
        if (admin == null) {
            throw new BizException("该租户超管账号不存在");
        }
        admin.setPassword(PasswordUtil.encode(password));
        userMapper.updateById(admin);
    }

    private SysTenant requireTenant(Long id) {
        SysTenant tenant = tenantMapper.selectById(id);
        if (tenant == null) {
            throw new BizException("租户不存在");
        }
        return tenant;
    }

    /** 租户编号自动生成：以 1000 为基数，取现有最大编号 +1 */
    private String nextTenantId() {
        List<String> ids = tenantMapper.selectList(Wrappers.<SysTenant>lambdaQuery()
                        .select(SysTenant::getTenantId))
                .stream().map(SysTenant::getTenantId).toList();
        int max = TENANT_ID_BASE;
        for (String id : ids) {
            if (StrUtil.isNumeric(id)) {
                max = Math.max(max, Integer.parseInt(id));
            }
        }
        return String.valueOf(max + 1);
    }

    private void initDefaultDepts(String tenantId) {
        for (int i = 0; i < DEFAULT_DEPTS.length; i++) {
            SysDept dept = new SysDept();
            dept.setTenantId(tenantId);
            dept.setParentId(0L);
            dept.setDeptName(DEFAULT_DEPTS[i][0]);
            dept.setIcon(DEFAULT_DEPTS[i][1]);
            dept.setSortNo(i + 1);
            dept.setStatus(1);
            deptMapper.insert(dept);
        }
    }
}
