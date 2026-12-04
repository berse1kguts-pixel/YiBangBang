# 衣帮帮 · 制衣 MES 系统 (YiBangBang MES)

> 基于 **Spring Boot 3 + Vue 3 + MySQL 8** 构建的新一代轻简制衣 MES 平台，以金蝶 ERP 作为核心数据源，支持多租户独立运营、车间现场工位高效交互与平台超管协同。

---

## 📚 官方技术与架构文档

系统文档已全面收敛整合为四大中文核心规范，详见 [docs/README.md](docs/README.md)：

* 📘 **[系统核心业务蓝图与领域规范](docs/系统核心业务蓝图与领域规范.md)**：成衣 BOM 辅助属性变体、工艺路线自由拓扑 Studio、裁床分包分菲与工序计件闭环、三层质检（项库 $\rightarrow$ 方案 $\rightarrow$ 路线挂接）、自主研发设计（立项/制版/审版/核价）与 WebCAD 轻量云预览。
* 🎨 **[前端交互与车间人机工程规范](docs/前端交互与车间人机工程规范.md)**：唐·诺曼《设计心理学》六大原则在车间落地细则、PC 端 `PageLayout` 单屏充满与零外层滚动条铁律、车间移动端（PDA/8寸车位平板）触控设计母版。
* 🛡️ **[工程复盘避坑指南与CI_CD流水线](docs/工程复盘避坑指南与CI_CD流水线.md)**：研发四大切肤避坑红线、存储过程热修与现代敏捷演进辨析、视图 I/O 机理与跨系统安全防腐层、Jenkins 自动化流水线发布规范。
* 🔌 **[外部系统对接规范](docs/4.%20外部系统对接规范.md)**：金蝶/华为 CAD 接入边界、adapter 与 support 职责、金蝶强类型请求结构、AI 编码合规检查清单。

---

## 🏗️ 架构全景

```text
YiBangBang/
├── AGENTS.md                     # AI 编码必读约定（外部系统接入红线与协作约束）
├── ybb-frontend/                 # 【租户端前端】Vue 3 + Vite 6 + Arco Design (PC 管理后台)
│   ├── src/layout/               # 顶栏 Header、侧边栏 Sidebar、PageLayout 单屏充满布局
│   ├── src/styles/theme.css      # 五套高定色彩主题（素雅本白、晨曦、森系、暖玉、琉璃）
│   ├── src/views/tenant/         # 核心业务视图：
│   │   ├── DevDesignProject/     # 自主研发设计（立项、制版、审版、核价）
│   │   ├── QcRecordManageView    # 质检报工三栏工作台与检验台账
│   │   ├── RoutingStudioView     # 工艺路线自由连线拓扑画布 Studio
│   │   ├── ProcessDictManageView # 独立标准工序库字典管理
│   │   ├── BomManageView         # 成衣 BOM 配方与金蝶云数据源无缝切换
│   │   └── CutPlanManageView     # 裁剪计划、床次管理与自动分包分菲
│   └── src/router/               # 动态租户权限与业务路由
│
├── ybb-app/                      # 【移动端 & 小程序】Vue 3 + Vite + uni-app (车间工位原生端)
│   ├── src/manifest.json         # 原生 App (Android 权限与全屏) 与微信小程序多端配置
│   ├── src/pages/index/          # 工位工作台首页 (大按键、在线状态、工人工价看板)
│   ├── src/pages/work/           # 扫码报工工作台、质检台账移动端 (红绿大按键、PDA扫码支持)
│   └── src/utils/request.js      # 统一网络请求拦截器 (Token 与租户 Header 注入)
│
├── ybb-backend/                  # 【后端工程】Maven 顶级多模块聚合工程
│   ├── pom.xml                   # 父工程 POM（Java 17, Spring Boot 3.2.4, MP 3.5.5）
│   ├── ybb-bootstrap/            # 系统启动主工程（SpringBoot 入口、application.yml 配置）
│   ├── ybb-tenant-biz/           # 租户核心业务；support/kingdee 放金蝶具体适配实现
│   ├── ybb-admin-platform/       # 平台 Admin 超管后台（多租户开通、金蝶账套授权监控）
│   ├── ybb-kingdee-adapter/      # 金蝶云星辰 OpenAPI 统一适配网关（多账套凭据池、物料/辅助属性同步）
│   └── ybb-common/               # 通用基类模块（多租户上下文隔离、统一结果 R、业务异常）
│
├── deploy/                       # 自动化运维与交付目录
│   ├── nginx/ybb-mes.conf        # Nginx 18089 端口统一反向代理（静态资源 + /api 代理）
│   ├── restart.sh                # 宿主机后端平滑启停与健康巡检脚本
│   └── env/env.prod.template     # 生产环境变量模板
│
├── Jenkinsfile                   # 自动化 CI/CD Pipeline（支持前后端一键独立构建部署）
├── sql/                          # MySQL 8.x DDL 脚本库（核心业务库、研发设计库）
└── docs/                         # 【文档中心】三大中文核心规范与交互原型库
    ├── README.md                 # 文档全景索引导航
    ├── 系统核心业务蓝图与领域规范.md
    ├── 前端交互与车间人机工程规范.md
    ├── 工程复盘避坑指南与CI_CD流水线.md
    ├── 4. 外部系统对接规范.md     # 外部系统接入边界与 AI 合规清单
    └── ui-prototypes/            # 质检工作台、路线 Studio、BOM 用料原型
```

---

## 🚀 部署与自动化运维

* **目标服务器**：`192.168.114.100` (SSH 端口: 10122)
* **数据库实例**：MySQL 8.x (`192.168.114.100:3306/ybb_mes` / 用户 `ybb_mes`)
* **服务运行端口**：
  * 后端 API：`:8088`
  * 租户前端 Nginx：`:18089`
* **Jenkins 自动化流水线**：`http://192.168.114.100:8090/job/YiBangBang-Pipeline/`
  * 支持模块化独立部署参数（`DEPLOY_TENANT_BACKEND` / `DEPLOY_TENANT_FRONTEND` 等）
  * 支持在对话中直接通过 Jenkins MCP 触发一键自动编译构建与无感发布。

---

## 🛠️ 核心技术栈

* **后端架构**：Java 17, Spring Boot 3.2.4, MyBatis-Plus 3.5.5, MySQL 8.x, Dynamic-Datasource
* **前端架构**：Vue 3.4+, Vite 6, Arco Design, Pinia, Vue Router 4, Less
* **工业集成**：金蝶云星辰 Open API (OAuth 2.0 / 签名鉴权), 纯 B/S 矢量 WebCAD 转码引擎
* **DevOps**：Jenkins Pipeline, Docker 容器化, Git, Nginx, Shell
