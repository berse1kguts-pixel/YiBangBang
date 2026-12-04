<template>
  <div class="menu-tree">
    <template v-for="node in nodes" :key="node.id">
      <div v-if="node.menuType === 'DIR'" class="menu-group">
        <button type="button" class="group-toggle" @click="toggle(node.id)">
          <span class="nav-icon">{{ node.icon || '📁' }}</span>
          <span class="group-name">{{ node.menuName }}</span>
          <span class="chevron" :class="{ open: !closed.includes(node.id) }">⌄</span>
        </button>
        <div v-show="!closed.includes(node.id)" class="menu-children">
          <SideMenu :nodes="node.children || []" :depth="depth + 1" />
        </div>
      </div>

      <router-link
        v-else
        :to="node.routePath || '/app/empty'"
        class="nav-item"
        active-class="active"
        :style="{ paddingLeft: `${12 + depth * 14}px` }"
      >
        <span class="leaf-icon">{{ node.icon || '📄' }}</span>
        <span class="nav-text">{{ node.menuName }}</span>
      </router-link>
    </template>
  </div>
</template>

<script setup>
import { ref } from 'vue'

defineOptions({ name: 'SideMenu' })

defineProps({
  nodes: { type: Array, default: () => [] },
  depth: { type: Number, default: 0 }
})

const closed = ref([])

function toggle(id) {
  const index = closed.value.indexOf(id)
  if (index >= 0) {
    closed.value.splice(index, 1)
  } else {
    closed.value.push(id)
  }
}
</script>

<style scoped>
.menu-tree {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.menu-group {
  display: flex;
  flex-direction: column;
}

.group-toggle {
  border: none;
  background: transparent;
  display: flex;
  align-items: center;
  gap: 9px;
  width: 100%;
  padding: 9px 10px;
  border-radius: 8px;
  cursor: pointer;
  color: var(--text-secondary);
  font-size: 13px;
  font-weight: 600;
  text-align: left;
  transition: background 0.15s ease;
}

.group-toggle:hover {
  background: var(--bg-subtle);
}

.nav-icon {
  width: 22px;
  height: 22px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  border-radius: 6px;
  background: var(--bg-subtle);
  flex: none;
}

.group-name {
  flex: 1;
}

.chevron {
  font-size: 13px;
  color: var(--text-muted);
  transition: transform 0.15s ease;
  transform: rotate(-90deg);
}

.chevron.open {
  transform: rotate(0deg);
}

.menu-children {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 2px 0 4px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 8px 10px;
  border-radius: 8px;
  color: var(--text-muted);
  font-size: 13px;
  text-decoration: none;
  transition: all 0.15s ease;
  min-height: 36px;
}

.nav-item:hover {
  background: var(--bg-subtle);
  color: var(--text-primary);
}

.nav-item.active {
  background: var(--accent-soft);
  color: var(--accent-primary);
  font-weight: 600;
}

.leaf-icon {
  width: 16px;
  text-align: center;
  font-size: 12px;
  flex: none;
}

.nav-text {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>
