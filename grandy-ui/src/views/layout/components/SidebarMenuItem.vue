<template>
  <el-sub-menu v-if="children.length" :index="menuIndex">
    <template #title>
      <el-icon><component :is="menuIcon" /></el-icon>
      <span>{{ menu.menuName }}</span>
    </template>
    <SidebarMenuItem
      v-for="child in children"
      :key="child.id"
      :menu="child"
      :parent-path="routePath"
    />
  </el-sub-menu>
  <el-menu-item v-else-if="routePath !== '/'" :index="routePath">
    <el-icon><component :is="menuIcon" /></el-icon>
    <span>{{ menu.menuName }}</span>
  </el-menu-item>
</template>

<script setup lang="ts">
import { computed, type Component } from 'vue'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import type { MenuTreeView } from '@/types/menu'

defineOptions({ name: 'SidebarMenuItem' })

const props = withDefaults(defineProps<{
  menu: MenuTreeView
  parentPath?: string
}>(), {
  parentPath: ''
})

function normalizePath(path?: string) {
  const value = path?.trim()
  if (!value) return props.parentPath || '/'
  if (value.startsWith('/')) return value
  return `${props.parentPath}/${value}`.replace(/\/+/g, '/')
}

const routePath = computed(() => normalizePath(props.menu.path))
const children = computed(() => (props.menu.children || []).filter((item) => item.visible !== '1' && item.status !== '0'))
const menuIndex = computed(() => routePath.value === '/' ? `menu-${props.menu.id}` : routePath.value)
const menuIcon = computed<Component>(() => {
  const icon = props.menu.icon?.replace(/^icon-/, '') || 'Menu'
  return (ElementPlusIconsVue as Record<string, Component>)[icon] || ElementPlusIconsVue.Menu
})
</script>
