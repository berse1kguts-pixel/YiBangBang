# 衣帮帮制衣 MES · 移动端与小程序工程 (ybb-app)

> 基于 **Vue 3 + Vite + uni-app** 构建的车间手持 PDA、车位平板与微信小程序统一移动端工程。

---

## 📱 核心模块与页面

1. **工作台首页 (`pages/index/index`)**：工人工号与工段在线状态展示、扫码报工与质检大入口、当日计件件数与预估工价；
2. **车间扫码报工 (`pages/work/scan-report`)**：
   - 纯净待机态（未扫码无虚假数据）；
   - 支持工业 PDA 硬件扫码枪（自动回车识别）与相机软扫码；
   - 扫码即确权带出扎单明细与待报工序；
   - 绿色拟物大按键 + 防重复点击 Loading 锁；
3. **质检巡检/终检台 (`pages/work/qc-inspection`)**：
   - 扫码自动匹配工段质检方案；
   - 默认全合格快速放行（服装 95% 以上合格率极速减负）；
   - 异常时快捷多选瑕疵（跳线、领口不对称、色差等），红绿语义大按键。

---

## 🛠️ 常用开发与构建命令

```bash
# 1. 运行 H5 移动端开发服务器 (浏览器直接按 F12 切换为手机/平板视角)
npm run dev:h5

# 2. 编译 H5 生产环境产物 (输出到 dist/build/h5/)
npm run build:h5

# 3. 编译微信小程序产物 (输出到 dist/build/mp-weixin/)
npm run build:mp-weixin

# 4. 原生 App 编译
npm run build:app
```

---

## ☁️ 在线打包指南（免本地配置安卓环境）

### 方式 1：使用 GitHub Actions 自动在线构建
* 本项目已内置 `.github/workflows/build-app.yml`；
* 代码推送到 GitHub 后，GitHub 自动在线执行编译并生成构建产物压缩包，直接在仓库的 **Actions** 标签页下载即可。

### 方式 2：使用在线云打包平台 / 网页服务生成 APK
* 平台直接读取 `src/manifest.json` 中的 Android 权限与 App 配置；
* 在线打出 `.apk` 原生安装包，直接安装到安卓 PDA 或车间平板上。
