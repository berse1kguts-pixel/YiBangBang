<template>
  <a-dropdown trigger="click" position="br" @select="handleSelect">
    <button type="button" class="theme-trigger">
      <span class="theme-dot" :style="{ background: schemeMeta.accentHex }"></span>
      <span class="theme-name">{{ schemeMeta.name }}</span>
      <span class="theme-fabric">{{ schemeMeta.fabric }}</span>
      <span class="caret"></span>
    </button>
    <template #content>
      <a-dgroup title="高定视觉方案 · 服装材质">
        <a-doption v-for="item in THEME_SCHEMES" :key="item.id" :value="item.id">
          <div class="scheme-option">
            <span class="scheme-dot" :style="{ background: item.accentHex }"></span>
            <div class="scheme-text">
              <div class="scheme-title">
                {{ item.name }}
              </div>
              <div class="scheme-desc">{{ item.fabric }}</div>
            </div>
            <span v-if="item.id === currentScheme" class="scheme-check">✓</span>
          </div>
        </a-doption>
      </a-dgroup>
      <a-dgroup title="织物密度">
        <a-doption v-for="w in FABRIC_WEIGHTS" :key="w.id" :value="w.id">
          <div class="scheme-option">
            <span class="fabric-swatch" :class="w.id"></span>
            <div class="scheme-text">
              <div class="scheme-title">{{ w.name }}</div>
              <div class="scheme-desc">{{ w.desc }}</div>
            </div>
            <span v-if="w.id === currentFabricWeight" class="scheme-check">✓</span>
          </div>
        </a-doption>
      </a-dgroup>
    </template>
  </a-dropdown>
</template>

<script setup>
import { Message } from '@arco-design/web-vue'
import { THEME_SCHEMES, themeState, setScheme, setFabricWeight } from '@/stores/theme'

const currentScheme = themeState.currentScheme
const schemeMeta = themeState.schemeMeta
const currentFabricWeight = themeState.currentFabricWeight
const fabricWeightLabel = themeState.fabricWeightLabel

const FABRIC_WEIGHTS = [
  { id: 'standard', name: '高支细纺 (细腻)', desc: '细密纱线，长时间排产不疲劳' },
  { id: 'heavyweight', name: '重磅粗纺 (浓郁)', desc: '粗纺肌理，成衣面料质感更强' }
]

function handleSelect(value) {
  if (value === 'standard' || value === 'heavyweight') {
    if (value === currentFabricWeight.value) return
    setFabricWeight(value)
    const found = FABRIC_WEIGHTS.find((w) => w.id === value)
    Message.success(`织物肌理已切换至「${found?.name}」`)
    return
  }
  if (value === currentScheme.value) return
  setScheme(value)
  const found = THEME_SCHEMES.find((s) => s.id === value)
  Message.success(`已切换至「${found?.name}」· 服装材质：${found?.fabric}`)
}
</script>

<style scoped>
.theme-trigger {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 6px 10px;
  border: 1px solid var(--border-subtle);
  border-radius: var(--radius-control);
  background: var(--bg-surface);
  color: var(--text-secondary);
  font: inherit;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: border-color 0.15s ease, background 0.15s ease;
}

.theme-trigger:hover {
  background: var(--bg-subtle);
  border-color: var(--accent-border);
}

.theme-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex: none;
}

.theme-name {
  white-space: nowrap;
}

.theme-fabric {
  max-width: 150px;
  min-width: 0;
  padding-left: 7px;
  border-left: 1px dashed var(--border-subtle);
  font-size: 10px;
  font-weight: 500;
  color: var(--text-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 用纯 CSS 三角形做下拉箭头，避免字符在不同字体下偏移、垂直不居中 */
.caret {
  flex: none;
  width: 0;
  height: 0;
  margin-left: 4px;
  border-left: 4px solid transparent;
  border-right: 4px solid transparent;
  border-top: 5px solid var(--text-muted);
  transition: transform 0.15s ease;
}

.fabric-swatch {
  width: 14px;
  height: 14px;
  border-radius: 3px;
  flex: none;
  border: 1px solid var(--border-subtle);
  background-color: var(--bg-subtle);
}

.fabric-swatch.standard {
  background-image:
    repeating-linear-gradient(0deg, rgba(15, 23, 42, 0.16) 0 1px, transparent 1px 3px),
    repeating-linear-gradient(90deg, rgba(15, 23, 42, 0.1) 0 1px, transparent 1px 3px);
}

.fabric-swatch.heavyweight {
  background-image:
    repeating-linear-gradient(0deg, rgba(15, 23, 42, 0.32) 0 2px, transparent 2px 4px),
    repeating-linear-gradient(90deg, rgba(15, 23, 42, 0.22) 0 2px, transparent 2px 4px);
}

.scheme-option {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 232px;
  padding: 2px 0;
}

.scheme-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  flex: none;
}

.scheme-text {
  flex: 1;
  min-width: 0;
}

.scheme-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
  line-height: 1.4;
}

.scheme-desc {
  font-size: 11px;
  color: var(--text-muted);
  line-height: 1.4;
}

.scheme-check {
  color: var(--accent-primary);
  font-weight: 700;
}
</style>
