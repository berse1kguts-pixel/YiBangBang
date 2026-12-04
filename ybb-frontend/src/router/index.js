import { createRouter, createWebHistory } from 'vue-router'
import { getProfile, getToken } from '@/api/http'
import { authState } from '@/stores/auth'

const routes = [
  { path: '/', redirect: '/login/tenant' },
  { path: '/login', redirect: '/login/tenant' },
  {
    path: '/login/platform',
    name: 'PlatformLogin',
    component: () => import('@/views/login/PlatformLoginView.vue'),
    meta: { title: '平台端登录', public: true }
  },
  {
    path: '/login/tenant',
    name: 'TenantLogin',
    component: () => import('@/views/login/TenantLoginView.vue'),
    meta: { title: '企业端登录', public: true }
  },
  {
    path: '/platform',
    component: () => import('@/layout/PlatformLayout.vue'),
    redirect: '/platform/tenants',
    children: [
      {
        path: 'tenants',
        name: 'PlatformTenants',
        component: () => import('@/views/platform/TenantManageView.vue'),
        meta: { title: '租户管理' }
      },
      {
        path: 'menus',
        name: 'PlatformMenus',
        component: () => import('@/views/platform/MenuManageView.vue'),
        meta: { title: '菜单管理' }
      },
      {
        path: 'users',
        name: 'PlatformUsers',
        component: () => import('@/views/platform/PlatformUserView.vue'),
        meta: { title: '平台用户' }
      },
      {
        path: 'slogans',
        name: 'PlatformSlogans',
        component: () => import('@/views/platform/SloganManageView.vue'),
        meta: { title: '提示语管理' }
      }
    ]
  },
  {
    path: '/app',
    component: () => import('@/layout/TenantLayout.vue'),
    redirect: '/app/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'TenantWorkbench',
        component: () => import('@/views/tenant/WorkbenchView.vue'),
        meta: { title: '工作台' }
      },
      {
        path: 'system/user',
        name: 'TenantUsers',
        component: () => import('@/views/tenant/UserManageView.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: 'system/role',
        name: 'TenantRoles',
        component: () => import('@/views/tenant/RoleManageView.vue'),
        meta: { title: '角色管理' }
      },
      {
        path: 'system/dept',
        name: 'TenantDepts',
        component: () => import('@/views/tenant/DeptManageView.vue'),
        meta: { title: '部门管理' }
      },
      {
        path: 'system/task',
        name: 'TenantTasks',
        component: () => import('@/views/tenant/TaskManageView.vue'),
        meta: { title: '任务管理' }
      },
      {
        path: 'system/message',
        name: 'TenantMessages',
        component: () => import('@/views/tenant/MessageCenterView.vue'),
        meta: { title: '业务通知中心', icon: '🔔' }
      },
      {
        path: 'system/open-center',
        name: 'TenantOpenCenter',
        component: () => import('@/views/tenant/OpenCenterView.vue'),
        meta: { title: '开放平台', icon: '🌐' }
      },
      {
        path: 'system/ai-qc-model',
        name: 'TenantAiQcModel',
        component: () => import('@/views/tenant/AiQcModelView.vue'),
        meta: { title: 'AI 质检模型', icon: '🤖' }
      },
      {
        path: 'dev/project',
        name: 'DevProject',
        component: () => import('@/views/tenant/dev/ProductDevListView.vue'),
        meta: { title: '产品开发' }
      },
      {
        path: 'dev/layout',
        name: 'DevLayout',
        component: () => import('@/views/tenant/dev/LayoutDesignView.vue'),
        meta: { title: '制版设计' }
      },
      {
        path: 'dev/review',
        name: 'DevReview',
        component: () => import('@/views/tenant/dev/DesignReviewView.vue'),
        meta: { title: '设计评审' }
      },
      {
        path: 'dev/pricing',
        name: 'DevPricing',
        component: () => import('@/views/tenant/dev/FirmPricingView.vue'),
        meta: { title: '成本核价' }
      },
      {
        path: 'production/schedule',
        name: 'TenantProductionSchedule',
        component: () => import('@/views/tenant/ProductionScheduleView.vue'),
        meta: { title: '生产任务与排产' }
      },
      {
        path: 'production/cut-plan',
        name: 'TenantCutPlan',
        component: () => import('@/views/tenant/CuttingPlanView.vue'),
        meta: { title: '裁剪计划与配料' }
      },
      {
        path: 'production/bundle',
        name: 'TenantBundle',
        component: () => import('@/views/tenant/BundleView.vue'),
        meta: { title: '裁片分包与流转' }
      },
      {
        path: 'production/outsource',
        name: 'TenantOutsource',
        component: () => import('@/views/tenant/OutsourcingView.vue'),
        meta: { title: '委外发出与回收' }
      },
      {
        path: 'production/report',
        name: 'TenantCutReport',
        component: () => import('@/views/tenant/CutReportView.vue'),
        meta: { title: '人员报工与进度' }
      },
      {
        path: 'production/team-plan',
        name: 'TenantTeamPlan',
        component: () => import('@/views/tenant/TeamPlanView.vue'),
        meta: { title: '班组计划与分配' }
      },
      {
        path: 'master/product',
        name: 'TenantProduct',
        component: () => import('@/views/tenant/ProductArchiveView.vue'),
        meta: { title: '商品档案' }
      },
      {
        path: 'master/bom',
        name: 'TenantBom',
        component: () => import('@/views/tenant/BomManageView.vue'),
        meta: { title: 'BOM管理' }
      },
      {
        path: 'master/routing',
        name: 'TenantRouting',
        component: () => import('@/views/tenant/RoutingListView.vue'),
        meta: { title: '工艺路线' }
      },
      {
        path: 'master/routing/studio',
        name: 'TenantRoutingStudio',
        component: () => import('@/views/tenant/RoutingStudioView.vue'),
        meta: { title: '工艺路线编辑' }
      },
      {
        path: 'master/process',
        name: 'TenantProcessDict',
        component: () => import('@/views/tenant/ProcessDictManageView.vue'),
        meta: { title: '工序管理' }
      },
      {
        path: 'master/team',
        name: 'TenantProductionTeam',
        component: () => import('@/views/tenant/ProductionTeamView.vue'),
        meta: { title: '生产班组' }
      },
      {
        path: 'master/factory',
        name: 'TenantFactoryArchive',
        component: () => import('@/views/tenant/FactoryArchiveView.vue'),
        meta: { title: '工厂档案' }
      },
      {
        path: 'equipment/list',
        name: 'TenantEquipmentList',
        component: () => import('@/views/tenant/EquipmentLedgerView.vue'),
        meta: { title: '设备台账' }
      },
      {
        path: 'equipment/inspect',
        name: 'TenantEquipmentInspect',
        component: () => import('@/views/tenant/EquipmentInspectionView.vue'),
        meta: { title: '设备巡检' }
      },
      {
        path: 'equipment/production-line',
        name: 'TenantProductionLine',
        component: () => import('@/views/tenant/ProductionLineView.vue'),
        meta: { title: '产线管理' }
      },
      {
        path: 'equipment/hanger-yield',
        name: 'TenantHangerYield',
        component: () => import('@/views/tenant/HangerYieldReportView.vue'),
        meta: { title: '吊挂产量报表' }
      },
      {
        path: 'reports/center',
        name: 'TenantReportCenter',
        component: () => import('@/views/tenant/ProductionReportCenterView.vue'),
        meta: { title: '生产与薪酬报表' }
      },
      {
        path: 'reports/kingdee',
        name: 'TenantKingdeeReport',
        component: () => import('@/views/tenant/KingdeeReportView.vue'),
        meta: { title: '金蝶报表' }
      },
      {
        path: 'reports/ops',
        name: 'TenantProductionOpsReport',
        component: () => import('@/views/tenant/ProductionOpsReportView.vue'),
        meta: { title: '生产经营报表' }
      },
      {
        path: 'quality/items',
        name: 'TenantQcItems',
        component: () => import('@/views/tenant/QcItemManageView.vue'),
        meta: { title: '质检项库' }
      },
      {
        path: 'quality/plans',
        name: 'TenantQcPlans',
        component: () => import('@/views/tenant/QcPlanManageView.vue'),
        meta: { title: '质检方案' }
      },
      {
        path: 'quality/records',
        name: 'TenantQcRecords',
        component: () => import('@/views/tenant/QcRecordManageView.vue'),
        meta: { title: '质检台账' }
      },
      {
        path: 'empty',
        name: 'TenantEmpty',
        component: () => import('@/views/tenant/NoMenuView.vue'),
        meta: { title: '暂无菜单' }
      },
      {
        path: ':pathMatch(.*)*',
        name: 'TenantPrototype',
        component: () => import('@/views/tenant/PrototypeView.vue')
      }
    ]
  },
  {
    path: '/print/bundle-labels',
    name: 'BundleLabelPrint',
    component: () => import('@/views/print/BundleLabelPrintView.vue'),
    meta: { title: '扎包标签打印' }
  },
  {
    path: '/m/cut-report',
    name: 'CutReportMobile',
    component: () => import('@/views/mobile/CutReportMobileView.vue'),
    meta: { title: '裁剪报工' }
  },
  { path: '/:pathMatch(.*)*', redirect: '/login/tenant' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const token = getToken()
  const profile = getProfile()

  if (to.meta.public) {
    if (token && profile) {
      return profile.userType === 'PLATFORM' ? '/platform/tenants' : '/app'
    }
    return true
  }

  if (!token || !profile) {
    return to.path.startsWith('/platform') ? '/login/platform' : '/login/tenant'
  }
  if (to.path.startsWith('/platform') && profile.userType !== 'PLATFORM') {
    return '/login/platform'
  }
  if (to.path.startsWith('/app') && profile.userType !== 'TENANT') {
    return '/login/tenant'
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · 衣帮帮 MES` : '衣帮帮 MES'
})

export default router
