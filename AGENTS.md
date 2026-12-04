# AI 协作约定（YiBangBang MES）

## 必读文档

在新增或修改外部系统对接代码前，必须先阅读：

- [docs/4. 外部系统对接规范.md](docs/4.%20外部系统对接规范.md)
- [docs/README.md](docs/README.md)

## 外部系统接入硬规则

1. 业务 `service` 包禁止新增 `Kd*`、`Kingdee*`、`WebCad*` 等具体外部系统实现类。
2. 金蝶具体实现类放 `ybb-tenant-biz/.../support/kingdee/`。
3. `ybb-kingdee-adapter` 严禁依赖 `ybb-tenant-biz`，不得引入 mapper、租户上下文或业务 VO。
4. 外部 API path、签名、token、HTTP transport 只能放 adapter，不得散落在业务代码。
5. 金蝶新接口必须按 `Params / Request / Response` 强类型结构，走 `KingdeeSdkClient`；自定义字段场景才用 `RawDataResponse`。
6. 租户凭证读取放 `support/<provider>`。
7. 当前阶段不做预防式 Provider 化大重构，不改 `ybb-kingdee-adapter` 模块名。

## 协作约束

- 本地禁止运行构建、编译或停进程，由用户手动 Build / 重启。
- Jenkins 部署必须等用户明确要求后触发。
- 代码改完先汇报“改了什么”，不要输出过程性解释。
