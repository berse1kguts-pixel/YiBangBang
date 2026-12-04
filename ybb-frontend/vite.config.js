import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import fs from 'fs'
import path from 'path'
import { resolve } from 'path'
import { replaceOklch, scanLegacy } from './build-utils/color-legacy.js'

// 本地开发时 SeaweedFS Filer 地址（与后端 SEAWEED_FILER_URL 保持一致），可通过环境变量覆盖
const seaweedTarget = process.env.VITE_SEAWEED_FILER_URL || 'http://192.168.114.100:18888'

// 旧内核（Chrome < 111 / Win7 终端 / 部分安卓 WebView）颜色兼容。
//
// 问题：Tailwind v4 的 @layer theme 全用 oklch() 定义颜色，Chrome 109 不认，
// var(--color-slate-300) 计算阶段失效 → 文字/背景变黑。
// 注意不能在 @theme 里「双写 fallback」：同名自定义属性只保留后声明的那条，
// 旧内核照样拿到 oklch()（除非包进 @supports (color: oklch(0 0 0))）。
//
// 做法：打包阶段把产物里的 oklch() 真正转译成 sRGB hex/rgba（等价
// @csstools/postcss-oklab-function 的 preserve: false），转换逻辑见 build-utils/color-legacy.js。
// 透明度修饰符产生的 color-mix(in oklab, …) 不用管：Tailwind 已经自带
// 「hex 兜底 + @supports (color: color-mix(in lab,red,red)) 守卫」，旧内核走兜底 hex。
function legacyColorSupport() {
  let outDir = ''

  // 逐个文件转换，返回转换后的 CSS
  const convert = (css, label) => {
    const { css: out, replaced, failed } = replaceOklch(css)
    if (replaced > 0) {
      console.log(`[legacy-color-support] ${label}: oklch → sRGB ${replaced} 处`)
    }
    if (failed.length > 0) {
      console.warn(
        `[legacy-color-support] ${label} 有 ${failed.length} 处 oklch() 无法转换：${failed.slice(0, 3).join(' | ')}`
      )
    }
    const left = scanLegacy(out)
    if (left.oklch > 0 || left.oklab > 0) {
      console.warn(`[legacy-color-support] ${label} 仍残留 oklch ${left.oklch} / oklab ${left.oklab} 处`)
    }
    return out
  }

  // closeBundle 兜底：直接扫 dist 里的 .css，防止 generateBundle 阶段资产还没写入
  const walk = (dir, hit = []) => {
    for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
      const full = path.join(dir, entry.name)
      if (entry.isDirectory()) walk(full, hit)
      else if (entry.name.endsWith('.css')) hit.push(full)
    }
    return hit
  }

  return {
    name: 'legacy-color-support',
    apply: 'build',
    configResolved(config) {
      outDir = config.build.outDir
    },
    generateBundle(_options, bundle) {
      for (const file of Object.values(bundle)) {
        if (file.type !== 'asset' || !file.fileName.endsWith('.css')) continue
        file.source = convert(String(file.source), file.fileName)
      }
    },
    closeBundle() {
      const dir = path.resolve(process.cwd(), outDir || 'dist')
      if (!fs.existsSync(dir)) return
      for (const file of walk(dir)) {
        const before = fs.readFileSync(file, 'utf8')
        if (!Object.values(scanLegacy(before)).some((n) => n > 0)) continue
        const after = convert(before, path.relative(dir, file))
        if (after !== before) fs.writeFileSync(file, after, 'utf8')
      }
    }
  }
}

export default defineConfig({
  plugins: [
    vue(),
    react({
      // Windows 路径是反斜杠，必须同时匹配 / 与 \
      include: /[\\/]bi-factory[\\/].*\.[tj]sx?$/
    }),
    tailwindcss(),
    legacyColorSupport(),
    // 复制 bi-factory 静态资源（头像等），保持原工程根路径可解析
    {
      name: 'copy-bi-factory-assets',
      apply: 'build',
      closeBundle() {
        const distDir = path.resolve(__dirname, 'dist')
        const srcAssets = path.resolve(__dirname, 'bi-factory/src/assets')
        const distAssets = path.resolve(distDir, 'bi-factory/src/assets')
        if (fs.existsSync(distDir) && fs.existsSync(srcAssets)) {
          fs.cpSync(srcAssets, distAssets, { recursive: true, force: true })
        }
      }
    }
  ],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src')
    }
  },
  build: {
    rollupOptions: {
      input: {
        main: resolve(__dirname, 'index.html'),
        'bi-factory': resolve(__dirname, 'bi-factory/index.html'),
        kingdee: resolve(__dirname, 'bi-factory/kingdee.html'),
        reports: resolve(__dirname, 'bi-factory/reports.html')
      }
    }
  },
  server: {
    port: 3000,
    host: '0.0.0.0',
    proxy: {
      '/api': {
        target: 'http://localhost:8088',
        changeOrigin: true
      },
      // 本地磁盘存储资源（/uploads/**）
      '/uploads': {
        target: 'http://localhost:8088',
        changeOrigin: true
      },
      // SeaweedFS 媒体资源（/seaweed/**），与线上 nginx 反代规则保持一致
      '/seaweed': {
        target: seaweedTarget,
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/seaweed/, '')
      }
    }
  }
})
