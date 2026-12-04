<template>
  <a-breadcrumb class="page-crumb">
    <a-breadcrumb-item>
      <router-link class="crumb-link" :to="homePath">首页</router-link>
    </a-breadcrumb-item>
    <a-breadcrumb-item v-for="(item, index) in crumbs" :key="index">
      {{ item }}
    </a-breadcrumb-item>
  </a-breadcrumb>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { authState } from '@/stores/auth'

const route = useRoute()

const homePath = computed(() =>
  route.path.startsWith('/platform') ? '/platform/tenants' : '/app'
)

function findChain(nodes, path, trail = []) {
  for (const node of nodes || []) {
    const next = [...trail, node]
    if (node.routePath === path) return next
    const found = findChain(node.children, path, next)
    if (found.length) return found
  }
  return []
}

const menuChain = computed(() => findChain(authState.profile?.menus || [], route.path))

const crumbs = computed(() => {
  if (menuChain.value.length) {
    return menuChain.value.map((node) => node.menuName)
  }
  if (route.path.startsWith('/platform')) {
    return ['平台管理', route.meta.title].filter(Boolean)
  }
  return [route.meta.title || '功能页面']
})
</script>
