/**
 * 全站枚举单一数据源（前端统一口径）
 *
 * 背景：历史上各页面各自硬编码中文映射，同一个 code 在不同页面显示不同文案
 * （如 PATROL 既叫「过程巡检」又叫「巡回检验」，ALL 既显示原始码又叫「全工段」），
 * 且前后端 code 集不一致（FIRST/FIRST_ARTICLE、GEN/GENERAL、SEW/SEWING）。
 * 本文件把所有枚举及别名收敛到一处，任何页面渲染中文都从这里取。
 *
 * 约定：
 * - key 为标准 code，value.label 为唯一中文口径，tone 为配色标记（供各页映射自己的色类）
 * - aliases 把历史/后端/前端各套 code 归一到标准 code
 * - 后端若将来提供 label，可在 overrideEnumLabels() 注入覆盖，页面无需改动
 */

// ── 检验阶段 / 工艺工段 ──────────────────────────────────────────────
// 标准 code 采用 md_process_category 的 CUT/SEW/PACK/IRON/SAFETY（与后端 QcInspectStage 一致）
const STAGE = {
  ALL: { label: '全工段', tone: 'gray' },
  CUT: { label: '裁剪', tone: 'orange' },
  SEW: { label: '缝制', tone: 'blue' },
  PACK: { label: '包装', tone: 'green' },
  IRON: { label: '整烫', tone: 'purple' },
  SAFETY: { label: '特检', tone: 'magenta' }
}
// 质检项库(qc_item.category)用 CUTTING/SEWING/... 另一套码，后端 QcCategory 用 CUT/SEW/PACK/IRON/SAFE
const STAGE_ALIAS = {
  FABRIC: 'CUT', CUTTING: 'CUT',
  SEWING: 'SEW',
  PACKING: 'PACK',
  IRONING: 'IRON',
  SAFE: 'SAFETY',
  OUTSOURCE: 'SEW',
  GEN: 'ALL', GENERAL: 'ALL'
}

// ── 检验类型（时机）──────────────────────────────────────────────────
// 后端 QcConstants: INSPECT_FIRST="FIRST" / INSPECT_PATROL="PATROL" / INSPECT_FINAL="FINAL" / INSPECT_INCOMING="INCOMING"
// 前端历史用 FIRST_ARTICLE，统一归到 FIRST
const INSPECT_TYPE = {
  FIRST: { label: '首件检验', tone: 'orange' },
  PATROL: { label: '巡回检验', tone: 'arcoblue' },
  FINAL: { label: '末件检验', tone: 'purple' },
  INCOMING: { label: '进料检验', tone: 'gold' }
}
const INSPECT_TYPE_ALIAS = { FIRST_ARTICLE: 'FIRST' }

// ── 抽样方式 ─────────────────────────────────────────────────────────
const SAMPLE_TYPE = {
  FULL: { label: '全检', tone: 'blue' },
  PERCENT: { label: '比例抽检', tone: 'green' },
  FIXED_QTY: { label: '固定件数', tone: 'orange' },
  AQL: { label: 'AQL 抽检', tone: 'purple' }
}
const SAMPLE_TYPE_ALIAS = { PERCENTAGE: 'PERCENT', FIXED: 'FIXED_QTY' }

// ── 缺陷等级 ─────────────────────────────────────────────────────────
const GRADE = {
  CRITICAL: { label: '致命', tone: 'red' },
  MAJOR: { label: '严重', tone: 'orange' },
  MINOR: { label: '轻微', tone: 'gray' }
}
const GRADE_ALIAS = { FATAL: 'CRITICAL', NORMAL: 'MINOR' }

// ── 检验方式 ─────────────────────────────────────────────────────────
// 质检项库用 VISUAL/RULER/INSTRUMENT/HAND，方案落库统一 VISUAL/MEASURE/TOUCH/TEST
const METHOD = {
  VISUAL: { label: '目测', tone: 'blue' },
  MEASURE: { label: '尺量', tone: 'green' },
  TOUCH: { label: '手感', tone: 'orange' },
  TEST: { label: '仪器', tone: 'purple' }
}
const METHOD_ALIAS = { RULER: 'MEASURE', HAND: 'TOUCH', INSTRUMENT: 'TEST' }

// ── 检验结果 ─────────────────────────────────────────────────────────
const INSPECT_RESULT = {
  PENDING: { label: '待复检', tone: 'gray' },
  PASS: { label: '合格放行', tone: 'green' },
  FAIL: { label: '不合格', tone: 'red' },
  REWORK: { label: '返修返工', tone: 'orange' },
  SCRAP: { label: '报废', tone: 'red' }
}
const INSPECT_RESULT_ALIAS = { NG: 'FAIL', OK: 'PASS' }

// ── 返修状态 ─────────────────────────────────────────────────────────
const REWORK_STATUS = {
  NONE: { label: '无需返修', tone: 'gray' },
  PENDING: { label: '待返修', tone: 'orange' },
  RESOLVED: { label: '已解决', tone: 'green' }
}

// ── 排产状态 ─────────────────────────────────────────────────────────
const SCHEDULE_STATUS = {
  DRAFT: { label: '草稿', tone: 'gray' },
  AUDITED: { label: '已审核', tone: 'arcoblue' },
  IN_PROD: { label: '生产中', tone: 'blue' },
  FINISHED: { label: '已完工', tone: 'green' },
  CLOSED: { label: '已关闭', tone: 'gray' }
}

// ── 扎包状态 ─────────────────────────────────────────────────────────
const BUNDLE_STATUS = {
  WAIT_ISSUE: { label: '待发扎', tone: 'orange' },
  ISSUED: { label: '已发扎', tone: 'arcoblue' },
  IN_PROGRESS: { label: '在制', tone: 'blue' },
  FINISHED: { label: '已完工', tone: 'green' },
  OUTSOURCE: { label: '外协中', tone: 'purple' },
  NORMAL: { label: '正常', tone: 'green' },
  VOID: { label: '已作废', tone: 'gray' }
}

// ── 方案类型 ─────────────────────────────────────────────────────────
const PLAN_TYPE = {
  STYLE: { label: '指定款号', tone: 'blue' },
  PROCESS: { label: '工序专用', tone: 'purple' },
  CATEGORY: { label: '品类通用', tone: 'gray' }
}

// ── 业务消息类型（与 NotificationBell / MessageCenter 对齐）─────────
const BIZ_TYPE = {
  TEAM_PLAN: { label: '生产任务', tone: 'arcoblue' },
  BOM_CHANGE: { label: 'BOM变更', tone: 'cyan' },
  PRODUCT_CHANGE: { label: '款式变更', tone: 'magenta' },
  QC_RECORD: { label: '质量检验', tone: 'orange' },
  DEV_DESIGN: { label: '研发设计', tone: 'purple' },
  KINGDEE_SYNC: { label: '金蝶同步', tone: 'green' }
}

const GROUPS = {
  stage: { items: STAGE, aliases: STAGE_ALIAS },
  inspectType: { items: INSPECT_TYPE, aliases: INSPECT_TYPE_ALIAS },
  sampleType: { items: SAMPLE_TYPE, aliases: SAMPLE_TYPE_ALIAS },
  grade: { items: GRADE, aliases: GRADE_ALIAS },
  method: { items: METHOD, aliases: METHOD_ALIAS },
  inspectResult: { items: INSPECT_RESULT, aliases: INSPECT_RESULT_ALIAS },
  reworkStatus: { items: REWORK_STATUS, aliases: {} },
  scheduleStatus: { items: SCHEDULE_STATUS, aliases: {} },
  bundleStatus: { items: BUNDLE_STATUS, aliases: {} },
  planType: { items: PLAN_TYPE, aliases: {} },
  bizType: { items: BIZ_TYPE, aliases: {} }
}

// 后端若提供 label，可注入覆盖（不改动各页面代码）
let labelOverrides = {}
export function overrideEnumLabels(map = {}) {
  labelOverrides = { ...labelOverrides, ...map }
}

/** 把历史/别名 code 归一到标准 code */
export function normalizeEnum(group, code) {
  if (code === undefined || code === null || code === '') return ''
  const key = String(code)
  const cfg = GROUPS[group]
  if (!cfg) return key
  if (Object.prototype.hasOwnProperty.call(cfg.items, key)) return key
  return cfg.aliases[key] || key
}

/** 取某个 code 的元数据 {label, tone}，未知 code 原样回显 */
export function enumMeta(group, code) {
  const key = normalizeEnum(group, code)
  if (!key) return { label: '-', tone: 'gray' }
  const cfg = GROUPS[group]
  const base = cfg?.items[key]
  const label = labelOverrides[`${group}.${key}`] || base?.label
  return label ? { label, tone: base?.tone || 'gray', code: key } : { label: String(code), tone: 'gray', code: key }
}

/** 取中文文案 */
export function enumLabel(group, code, fallback = '-') {
  if (code === undefined || code === null || code === '') return fallback
  return enumMeta(group, code).label
}

/** 取配色标记（各页面映射到自己的 CSS 类） */
export function enumTone(group, code) {
  return enumMeta(group, code).tone
}

/** 生成下拉选项 [{value, label, tone}]，可传动态字典覆盖（如工段字典） */
export function enumOptions(group, dynamicDict = []) {
  const cfg = GROUPS[group]
  if (!cfg) return []
  const dynamic = Array.isArray(dynamicDict) ? dynamicDict : []
  return Object.entries(cfg.items).map(([value, item]) => {
    const hit = dynamic.find(d => d.categoryCode === value || d.code === value)
    return {
      value,
      label: labelOverrides[`${group}.${value}`] || hit?.categoryName || hit?.label || item.label,
      tone: item.tone
    }
  })
}

/**
 * 工段文案：后端字典优先（租户可自定义工段名），固定项（ALL）与未知码走统一枚举。
 * 兼容调用方传入的数组（workSections / categoryList 字段名不同）。
 */
export function stageLabel(code, dynamicDict = []) {
  if (code === undefined || code === null || code === '') return '-'
  const key = normalizeEnum('stage', code)
  const hit = (Array.isArray(dynamicDict) ? dynamicDict : []).find(
    d => d.categoryCode === key || d.categoryCode === code || d.code === key
  )
  if (hit?.categoryName) return hit.categoryName
  return enumLabel('stage', key, String(code))
}

/** 便捷别名，方便各页面按原函数名迁移 */
export const stageOptions = (dict) => enumOptions('stage', dict)
export const inspectTypeOptions = () => enumOptions('inspectType')
export const sampleTypeOptions = () => enumOptions('sampleType')
export const gradeOptions = () => enumOptions('grade')
export const methodOptions = () => enumOptions('method')

/** 抽样方式完整描述（含比例/件数/AQL 标准，需 record 对象） */
export function sampleLabel(record) {
  if (!record) return '-'
  if (record.sampleType === 'FULL') return enumLabel('sampleType', 'FULL')
  if (record.sampleType === 'AQL') return String(record.aqlStandard || '').replace('AQL_', 'AQL ') || enumLabel('sampleType', 'AQL')
  if (record.sampleType === 'FIXED_QTY') return `固定 ${record.fixedSampleQty ?? 5} 件`
  return `比例 ${record.sampleRate ?? 10}%`
}

/** 把质检项库的检验方式 code 转成方案落库的 code */
export function normalizeMethod(code) {
  return normalizeEnum('method', code)
}
