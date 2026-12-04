/**
 * 旧内核颜色兼容：把 CSS 里的 oklch() 转译成 sRGB（hex / rgba）。
 *
 * 背景
 * ----
 * Tailwind v4 的默认调色板全部用 oklch() 定义，产物 CSS 里的 @layer theme 会写成：
 *     --color-slate-300: oklch(86.9% .022 252.894);
 * Chrome < 111（Win7 上最后的 Chrome 109、部分安卓 WebView）不认识 oklch()，
 * var(--color-slate-300) 在计算阶段失效，文字/背景直接变黑。
 *
 * 为什么不在 @theme 里覆盖成 hex（双写 fallback 也不行）
 * ------------------------------------------------
 * 同名自定义属性只保留后声明的那条，旧内核照样会拿到 oklch()。
 * 唯一稳的做法是在打包阶段把 oklch() 真正替换掉（等价于
 * @csstools/postcss-oklab-function 的 preserve: false）。
 *
 * 这里自己实现转换，不引第三方依赖：oklch → oklab → LMS → 线性 sRGB → gamma。
 * 结果与浏览器一致（通道越界按 clamp 处理）。
 */

/** 颜色分量钳制到 [0, 1] */
const clamp01 = (v) => (v < 0 ? 0 : v > 1 ? 1 : v)

/** gamma 编码：线性 sRGB → sRGB */
function gammaEncode(x) {
  const c = clamp01(x)
  return c <= 0.0031308 ? 12.92 * c : 1.055 * Math.pow(c, 1 / 2.4) - 0.055
}

/**
 * oklch → sRGB
 * @param {number} L 亮度，0~1
 * @param {number} C 彩度，>= 0
 * @param {number} H 色相角，度
 * @returns {[number, number, number]} 0~255 整数
 */
export function oklchToRgb(L, C, H) {
  const rad = (H * Math.PI) / 180
  const a = C * Math.cos(rad)
  const b = C * Math.sin(rad)

  // oklab → LMS'（立方根域）
  const l_ = L + 0.3963377774 * a + 0.2158037573 * b
  const m_ = L - 0.1055613458 * a - 0.0638541728 * b
  const s_ = L - 0.0894841775 * a - 1.291485548 * b

  const l = l_ * l_ * l_
  const m = m_ * m_ * m_
  const s = s_ * s_ * s_

  // LMS → 线性 sRGB
  const lr = 4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s
  const lg = -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s
  const lb = -0.0041960863 * l - 0.7034186147 * m + 1.707614701 * s

  return [
    Math.round(gammaEncode(lr) * 255),
    Math.round(gammaEncode(lg) * 255),
    Math.round(gammaEncode(lb) * 255)
  ]
}

const toHex2 = (n) => (n < 16 ? '0' : '') + n.toString(16)

/** 解析 oklch() 内的参数文本 */
function parseOklchArgs(args) {
  const [mainRaw, alphaRaw] = args.split('/')
  const main = mainRaw.trim().split(/\s+/)
  if (main.length < 3) return null
  const num = (token, scale) => {
    if (token === 'none') return 0
    const v = parseFloat(token)
    if (Number.isNaN(v)) return null
    return token.trim().endsWith('%') ? v / 100 * scale : v
  }
  const L = num(main[0], 1) // 0~100% 或 0~1，统一成 0~1
  const C = num(main[1], 0.4) // 百分比彩度按 0.4 上限折算（实际产物里都是纯数字）
  const H = num(main[2], 360) // 百分比色相按 360 折算
  if (L === null || C === null || H === null) return null

  let alpha = null
  if (alphaRaw !== undefined) {
    const t = alphaRaw.trim()
    if (t === 'none') alpha = 0
    else {
      const v = parseFloat(t)
      if (Number.isNaN(v)) return null
      alpha = t.endsWith('%') ? v / 100 : v
    }
  }
  return { L: L > 1 ? L / 100 : L, C, H, alpha }
}

/** 把一个 oklch(...) 文本转成 hex 或 rgba(...) 文本 */
export function oklchToCss(text) {
  const inner = text.slice(text.indexOf('(') + 1, -1)
  const parsed = parseOklchArgs(inner)
  if (!parsed) return null
  const [r, g, b] = oklchToRgb(parsed.L, parsed.C, parsed.H)
  if (parsed.alpha === null || parsed.alpha >= 1) {
    return `#${toHex2(r)}${toHex2(g)}${toHex2(b)}`
  }
  const a = Math.round(parsed.alpha * 1000) / 1000
  return `rgba(${r},${g},${b},${a})`
}

/**
 * 替换 CSS 文本里所有 oklch(...) 为 sRGB。
 * @param {string} css 源 CSS
 * @returns {{css: string, replaced: number, failed: string[]}}
 */
export function replaceOklch(css) {
  const failed = []
  let replaced = 0
  // 括号内不含嵌套括号，OKLCH 参数里不会出现括号
  const out = css.replace(/oklch\(([^()]*)\)/g, (full) => {
    const converted = oklchToCss(full)
    if (!converted) {
      failed.push(full)
      return full
    }
    replaced += 1
    return converted
  })
  return { css: out, replaced, failed }
}

/** 统计 CSS 里各类旧内核不支持的语法 */
export function scanLegacy(css) {
  return {
    oklch: (css.match(/oklch\(/g) || []).length,
    oklab: (css.match(/oklab\(/g) || []).length,
    colorMix: (css.match(/color-mix\(/g) || []).length
  }
}
