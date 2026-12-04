<template>
  <div class="lp-page">
    <div class="lp-toolbar">
      <span class="lp-title">扎包标签打印</span>
      <a-select v-model="sizeKey" :options="sizeOptions" style="width: 180px" />
      <span class="lp-batch">{{ batchNo || '-' }}</span>
      <span class="lp-tip">共 {{ labels.length }} 张标签</span>
      <a-button type="primary" @click="doPrint">
        <template #icon><icon-printer /></template>打印
      </a-button>
    </div>

    <div class="lp-preview">
      <div
        v-for="(label, index) in labels"
        :key="label.bundleNo + '-' + index"
        class="lp-label"
        :class="{ 'lp-last': index === labels.length - 1 }"
        :style="labelStyle"
      >
        <div class="lp-main">
          <div class="lp-no">{{ label.bundleNo }}</div>
          <div class="lp-lines">
            <div class="lp-line">{{ label.productNumber || '-' }}</div>
            <div class="lp-line">{{ label.productName || '-' }}</div>
            <div class="lp-line">{{ label.colorName || '-' }}</div>
            <div class="lp-line">{{ label.sizeCode || '-' }}</div>
          </div>
          <div class="lp-meta">
            <span class="lp-qty">{{ label.qty }} 件</span>
            <span class="lp-cut">{{ label.cutPlanNo || '' }} · 床次 {{ label.bedNo || '-' }}</span>
          </div>
        </div>
        <div class="lp-qr">
          <img :src="label.qr" alt="扎号二维码">
        </div>
      </div>
      <a-empty v-if="!labels.length" description="没有可打印的标签" />
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import QRCode from 'qrcode'
import { Message } from '@arco-design/web-vue'

const PRINT_KEY = 'ybb:bundle-label-print'

// 常见竖向标签纸规格（宽 × 高），以 50mm × 80mm 为内容设计基准
// qr 为该规格下的二维码首选边长（mm），超出剩余空间时会自动等比缩小
const sizeOptions = [
  { value: '30x50', label: '30 × 50 mm', width: 30, height: 50, qr: 14 },
  { value: '40x60', label: '40 × 60 mm', width: 40, height: 60, qr: 14 },
  { value: '50x80', label: '50 × 80 mm', width: 50, height: 80, qr: 22 },
  { value: '60x100', label: '60 × 100 mm', width: 60, height: 100, qr: 30 }
]

const sizeKey = ref('50x80')
const labels = ref([])
const batchNo = ref('')

const currentSize = computed(() => sizeOptions.find((item) => item.value === sizeKey.value) || sizeOptions[2])
const labelStyle = computed(() => ({
  '--lp-w': currentSize.value.width,
  '--lp-h': currentSize.value.height,
  '--lp-scale': currentSize.value.width / 50,
  '--lp-qr': currentSize.value.qr
}))

let pageStyle = null

function applyPageSize() {
  if (!pageStyle) {
    pageStyle = document.createElement('style')
    document.head.appendChild(pageStyle)
  }
  pageStyle.textContent = `@page { size: ${currentSize.value.width}mm ${currentSize.value.height}mm; margin: 1mm; }`
}

function qty(value) {
  if (value === null || value === undefined || value === '') return '0'
  const num = Number(value)
  return Number.isNaN(num) ? String(value) : String(Math.round(num * 100) / 100)
}

async function buildLabels(bundles) {
  const result = []
  for (const bundle of bundles) {
    if (!bundle.bundleNo) continue
    const qr = await QRCode.toDataURL(bundle.bundleNo, {
      width: 320,
      margin: 1,
      errorCorrectionLevel: 'M'
    })
    result.push({ ...bundle, qty: qty(bundle.qty), qr })
  }
  labels.value = result
}

function doPrint() {
  window.print()
}

watch(sizeKey, applyPageSize)

onMounted(async () => {
  document.body.classList.add('lp-print-page')
  applyPageSize()
  let payload = null
  try {
    payload = JSON.parse(localStorage.getItem(PRINT_KEY) || 'null')
  } catch (e) {
    payload = null
  }
  if (!payload?.bundles?.length) {
    Message.warning('没有待打印的标签数据')
    return
  }
  batchNo.value = payload.batchNo || ''
  await buildLabels(payload.bundles)
})

onBeforeUnmount(() => {
  document.body.classList.remove('lp-print-page')
  if (pageStyle) pageStyle.remove()
  localStorage.removeItem(PRINT_KEY)
})
</script>

<style>
body.lp-print-page {
  height: auto;
  min-height: 100%;
  background: #f2f3f5;
}

.lp-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.lp-toolbar {
  position: sticky;
  top: 0;
  z-index: 1;
  flex: none;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 20px;
  background: #fff;
  border-bottom: 1px solid #e5e6eb;
}

.lp-title {
  font-size: 16px;
  font-weight: 700;
  color: #1d2129;
}

.lp-batch {
  font-size: 13px;
  color: #4e5969;
}

.lp-tip {
  margin-left: auto;
  font-size: 13px;
  color: #86909c;
}

.lp-preview {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  align-content: flex-start;
  gap: 12px;
  padding: 20px;
}

.lp-label {
  width: calc(var(--lp-w) * 1mm);
  height: calc(var(--lp-h) * 1mm);
  flex: none;
  background: #fff;
  border: calc(var(--lp-scale) * 0.4mm) solid #1d2129;
  border-radius: calc(var(--lp-scale) * 1.2mm);
  /* 顶部预留打孔区，扎号及信息整体下移 */
  padding: calc(var(--lp-scale) * 10mm) calc(var(--lp-scale) * 2mm) calc(var(--lp-scale) * 2mm);
  display: flex;
  flex-direction: column;
  gap: calc(var(--lp-scale) * 1mm);
  overflow: hidden;
}

.lp-main {
  flex: none;
  width: 100%;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.lp-no {
  font-family: Consolas, monospace;
  font-size: calc(var(--lp-scale) * 15pt);
  font-weight: 700;
  line-height: 1.15;
  text-align: center;
  letter-spacing: 0.2px;
}

.lp-lines {
  margin-top: calc(var(--lp-scale) * 2mm);
  display: grid;
  row-gap: calc(var(--lp-scale) * 1.2mm);
}

.lp-line {
  font-size: calc(var(--lp-scale) * 11pt);
  font-weight: 500;
  line-height: 1.35;
  text-align: center;
  color: #1d2129;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.lp-meta {
  margin-top: calc(var(--lp-scale) * 3mm);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: calc(var(--lp-scale) * 1mm);
  font-size: calc(var(--lp-scale) * 9pt);
  text-align: center;
}

.lp-qty {
  font-size: calc(var(--lp-scale) * 13pt);
  font-weight: 700;
  color: #1d2129;
}

.lp-cut {
  color: #4e5969;
}

.lp-qr {
  width: 100%;
  flex: 1 1 auto;
  min-height: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.lp-qr img {
  width: calc(var(--lp-qr) * 1mm);
  height: calc(var(--lp-qr) * 1mm);
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
  display: block;
}

@media print {
  body.lp-print-page {
    background: #fff;
  }

  .lp-toolbar {
    display: none;
  }

  .lp-preview {
    display: block;
    padding: 0;
  }

  .lp-label {
    page-break-after: always;
    break-after: page;
  }

  .lp-label.lp-last {
    page-break-after: auto;
    break-after: auto;
  }
}
</style>
