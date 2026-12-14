<template>
  <el-menu
    ref="menu"
    :default-active="activePath"
    :collapse="collapsed"
    :default-openeds="openGroups"
    router
    class="admin-nav-menu"
    @select="emit('select')"
  >
    <template v-for="group in groups" :key="group.key">
      <el-menu-item v-if="group.direct && group.items[0]" :index="group.items[0].path">
        <el-icon><component :is="group.icon" /></el-icon>
        <template #title>{{ group.label }}</template>
      </el-menu-item>
      <el-sub-menu v-else :index="group.key">
        <template #title>
          <el-icon><component :is="group.icon" /></el-icon>
          <span>{{ group.label }}</span>
        </template>
        <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
          {{ item.label }}
        </el-menu-item>
      </el-sub-menu>
    </template>
  </el-menu>
</template>

<script setup lang="ts">
import { ref, watch, type Component } from 'vue'

export type AdminNavItem = {
  label: string
  path: string
  permission: string
  keywords?: string[]
}

export type AdminNavGroup = {
  key: string
  label: string
  icon: Component
  items: AdminNavItem[]
  direct?: boolean
}

const props = withDefaults(defineProps<{
  groups: AdminNavGroup[]
  activePath: string
  collapsed?: boolean
}>(), {
  collapsed: false,
})

const menu = ref<{ open: (key: string) => void }>()
const openGroups = ['workspace', 'content']
watch(() => [props.activePath, props.groups, props.collapsed] as const, ([path, groups, collapsed]) => {
  if (collapsed) return
  const matches = groups.flatMap(group => group.items
    .filter(item => path === item.path || path.startsWith(item.path + '/'))
    .map(item => ({ group, length: item.path.length })))
  const active = matches.sort((a, b) => b.length - a.length)[0]?.group
  if (active) menu.value?.open(active.key)
}, { flush: 'post', immediate: true })

const emit = defineEmits<{ select: [] }>()
</script>

<style scoped>
.admin-nav-menu { width:100%;padding:0 10px 13px;background:transparent;border:0;--el-menu-bg-color:transparent;--el-menu-active-color:var(--kl-accent);--el-menu-hover-bg-color:var(--admin-selected); }
.admin-nav-menu:not(.el-menu--collapse) { width:100%; }
.admin-nav-menu:not(.el-menu--collapse) :deep(.el-sub-menu__title) { height:35px;font-size:12px;font-weight:720;letter-spacing:.02em }
.admin-nav-menu:not(.el-menu--collapse) :deep(.el-sub-menu .el-menu-item) { height:34px;min-width:0;padding-right:8px;font-size:13px }
.admin-nav-menu :deep(.el-menu-item.is-active) { background:var(--admin-selected);box-shadow:inset 0 0 0 1px #779bf124; }
.admin-nav-menu.el-menu--collapse { padding-inline:5px }
</style>
