import { ref, computed } from 'vue'

/**
 * 五套高定视觉方案元信息。
 * 与 src/styles/theme.css 中的 [data-scheme] 选择器一一对应。
 */
export const THEME_SCHEMES = [
  {
    id: 'plain',
    name: '素雅本白',
    subtitle: 'Pure Alabaster',
    fabric: '高支纯白平纹精梳棉',
    description: '纯素面本白画布，印刷级高对比度，长时间排产零视觉疲劳',
    accentHex: '#2563EB',
    bgHex: '#F6F7F9',
    radius: '14px'
  },
  {
    id: 'nordic',
    name: '云端晨曦',
    subtitle: 'Nordic Air',
    fabric: '120 支双股精梳牛津纺棉',
    description: '精梳棉白与冷瓷灰基底，冰川蓝织唛，清爽的现代 SaaS 气质',
    accentHex: '#1D4ED8',
    bgHex: '#F1F5F9',
    radius: '16px'
  },
  {
    id: 'botanical',
    name: '鼠尾草森系',
    subtitle: 'Botanical Atelier',
    fabric: '比利时原生态竹节亚麻',
    description: '草木染鼠尾草绿与微暖原麻色，天然环保的高定服饰质感',
    accentHex: '#145338',
    bgHex: '#EEF2EB',
    radius: '18px'
  },
  {
    id: 'cashmere',
    name: '丝绸暖玉',
    subtitle: 'Silk & Cashmere',
    fabric: '意式人字斜纹羊绒呢',
    description: '暖驼米色人字呢画布，赤陶琥珀金织唛，温润如玉',
    accentHex: '#9A3412',
    bgHex: '#F4EFE8',
    radius: '14px'
  },
  {
    id: 'glacier',
    name: '冰川琉璃',
    subtitle: 'Glacier Glass',
    fabric: '重磅桑蚕丝提花欧根纱',
    description: '冰川青灰丝绸提花为底，青碧深海蓝交互色，丝滑垂坠',
    accentHex: '#0F766E',
    bgHex: '#ECF3F8',
    radius: '18px'
  }
]

const STORAGE_KEY = 'ybb-theme-scheme'
const FABRIC_STORAGE_KEY = 'ybb-theme-fabric-weight'
/* 原型默认展示的是「鼠尾草森系」，作为默认视觉主题（带真实亚麻布纹） */
const DEFAULT_SCHEME = 'botanical'
const DEFAULT_FABRIC_WEIGHT = 'standard'

function readStoredScheme() {
  try {
    const saved = localStorage.getItem(STORAGE_KEY)
    return THEME_SCHEMES.some((s) => s.id === saved) ? saved : DEFAULT_SCHEME
  } catch {
    return DEFAULT_SCHEME
  }
}

function readStoredFabricWeight() {
  try {
    const saved = localStorage.getItem(FABRIC_STORAGE_KEY)
    return saved === 'heavyweight' ? 'heavyweight' : DEFAULT_FABRIC_WEIGHT
  } catch {
    return DEFAULT_FABRIC_WEIGHT
  }
}

const currentScheme = ref(readStoredScheme())
const currentFabricWeight = ref(readStoredFabricWeight())

/**
 * 把主题与织物密度写到 <html> 上，CSS 变量 / 材质选择器由此生效。
 */
function applyToDocument() {
  document.documentElement.setAttribute('data-scheme', currentScheme.value)
  document.documentElement.setAttribute('data-fabric-weight', currentFabricWeight.value)
}

applyToDocument()

export const themeState = {
  currentScheme,
  currentFabricWeight,
  schemeMeta: computed(
    () => THEME_SCHEMES.find((s) => s.id === currentScheme.value) || THEME_SCHEMES[0]
  ),
  fabricWeightLabel: computed(() =>
    currentFabricWeight.value === 'heavyweight' ? '重磅粗纺 (浓郁)' : '高支细纺 (细腻)'
  )
}

/**
 * 切换主题并持久化，供顶栏选择器调用。
 */
export function setScheme(schemeId) {
  if (!THEME_SCHEMES.some((s) => s.id === schemeId)) return
  currentScheme.value = schemeId
  applyToDocument()
  try {
    localStorage.setItem(STORAGE_KEY, schemeId)
  } catch {
    /* 隐私模式下写入失败时忽略，本次会话仍然生效 */
  }
}

/**
 * 切换织物密度：高支细纺 / 重磅粗纺（素雅本白下不产生暗纹）
 */
export function setFabricWeight(weight) {
  if (weight !== 'standard' && weight !== 'heavyweight') return
  currentFabricWeight.value = weight
  applyToDocument()
  try {
    localStorage.setItem(FABRIC_STORAGE_KEY, weight)
  } catch {
    /* 隐私模式下写入失败时忽略，本次会话仍然生效 */
  }
}
