# 衣帮帮制衣 MES · 官方技术文档中心

> **文档中心定位**：全系统高度整合的统一知识资产总览。告别散落碎片，收敛为四大权威中文规范。

---

## 📚 核心文档全景地图

```
docs/
├── README.md                                  # [本文件] 全局总览与导航
├── 1. 系统核心业务蓝图与领域规范.md           # 业务全景：BOM工艺路线/裁床分菲计件/质检方案/研发设计WebCAD
├── 2. 前端交互与车间人机工程规范.md           # 交互规范：PC单屏充满表格/移动端PDA触控母版/诺曼6大交互原则
├── 3. 工程复盘避坑指南与CI_CD流水线.md        # 工程底线：研发避坑红线/架构演进辨析/Jenkins流水线/提交铁律
├── 4. 外部系统对接规范.md                     # 接入边界：金蝶/华为CAD/adapter/support/AI 合规检查清单
└── ui-prototypes/                             # 交互原型资产库
    ├── qc-workbench-prototype.html           # 质检报工三栏工作台原型
    ├── routing-editor.html                   # 工艺路线编辑器原型
    ├── bom-card.html                         # BOM 卡片与用料原型
    ├── bom-process-card.html                 # 工序卡片原型
    └── ybb-mes-multi-tenant-preview.html     # 高定色彩主题预览原型
```

---

## 📌 四大核心规范直达

### 1. [系统核心业务蓝图与领域规范.md](file:///d:/program/code/YiBangBang/docs/系统核心业务蓝图与领域规范.md)
* **成衣 BOM 辅助属性与工序路线解耦**：打通金蝶 SDK 辅助属性，成衣父件与物料子件分录一对多映射，支持本地配方与云端 BOM 切换；
* **自由连线画布与工序库**：独立工序字典，支持工序节点自由连线拓扑与工序投料精准配送；
* **裁床扎单分菲与计件闭环**：计划裁剪 $\rightarrow$ 扎包拆分 $\rightarrow$ 条码菲票打印 $\rightarrow$ 工位扫码流转 $\rightarrow$ 计件工资结算；
* **三层质量管理标准**：收敛确立「质检项库 $\rightarrow$ 质检方案 $\rightarrow$ 工艺路线挂方案」标准架构；
* **自主研发设计与 WebCAD**：研发款式一键生成金蝶物料商品，废弃桌面代理，采用纯 B/S 矢量转码在线审版。

---

### 2. [前端交互与车间人机工程规范.md](file:///d:/program/code/YiBangBang/docs/前端交互与车间人机工程规范.md)
* **唐·诺曼《设计心理学》六大原则**：车间大按键立体微凸（示能）、扫码待机呼吸光晕（意符）、工段从左到右动线映射（映射）、毫秒级触控微动效与防重锁（反馈）、未扫码禁止录入刚性防呆（约束）、织唛菲票与纸样隐喻（概念模型）；
* **PC 端单屏充满铁律**：`PageLayout` 视口 100% 充满，外层绝对无滚动条，表头吸顶且继承主题微色调 `var(--bg-subtle)`，操作列固定不折行；
* **移动端 (PDA/车位平板) 触控母版**：扫码即确权、信息无感带出、默认全合格放行、异常点疵点极简闭环。

---

### 3. [工程复盘避坑指南与CI_CD流水线.md](file:///d:/program/code/YiBangBang/docs/工程复盘避坑指南与CI_CD流水线.md)
* **研发四大避坑红线**：坚决干掉未扫码假数据；弹窗关闭按钮防重叠自查；MES 坚决不自建重型 WMS 仓储（账面 100% 留给金蝶）；剔除伪需求客户端；
* **存储过程演进与视图辨析**：存储过程热修与网络 RTT 节省深度剖析；普通视图无法降低主表 I/O 纠偏；跨系统只读视图作为安全防腐层的最佳实践；
* **Jenkins 持续集成与发布部署**：Pipeline 模块化部署参数与运维直连；
* **提交与部署铁律**：改完必须先向用户汇报改动并明确询问“是否提交/部署”，得到明确肯定答复后方可执行，严禁自动 Commit/Push。

---

### 4. [外部系统对接规范.md](file:///d:/program/code/YiBangBang/docs/4.%20外部系统对接规范.md)
* **边界先行**：业务 `service` 不出现金蝶/华为 CAD 具体实现类；adapter 零租户 DB 依赖；`support/<provider>` 只做租户侧适配支撑；
* **金蝶存量边界**：`KdBomService`、`KdProductService`、`KdMoTaskService` 等统一放 `tenant/support/kingdee/`，禁止回迁业务包；
* **新接口统一结构**：`Params / Request / Response` + `KingdeeSdkClient`，自定义字段才用 `RawDataResponse`；
* **AI 合规清单**：新增外部系统代码前必须逐项核对，当前阶段不做预防式 Provider 化大重构。
