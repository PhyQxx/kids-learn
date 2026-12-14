<template>
  <el-container class="admin-layout">
    <el-aside v-if="!isMobile" :width="isCollapse ? '72px' : '232px'" class="aside">
      <div class="logo" :class="{ collapsed: isCollapse }">
        <span class="logo-mark"><svg class="planet-mark" viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="6"/><ellipse cx="12" cy="12" rx="10" ry="3.5" transform="rotate(-35 12 12)"/><path d="M20 3v4m-2-2h4"/></svg></span>
        <div v-show="!isCollapse" class="logo-copy">
          <span class="logo-title">趣学星球</span>
          <small>运营控制台</small>
        </div>
      </div>
      <div v-if="!userStore.userInfo" class="menu-skeleton" aria-label="正在加载菜单">
        <el-skeleton :rows="8" animated />
      </div>
      <AdminNavMenu v-else :groups="visibleGroups" :active-path="route.path" :collapsed="isCollapse" />
      <div v-if="!isCollapse && userStore.userInfo" class="aside-account"><el-avatar :size="30" class="admin-avatar">{{ userInitial }}</el-avatar><div><b>{{ userDisplayName }}</b><small>{{ userStore.isAdmin ? '管理员' : '后台用户' }}</small></div></div>
    </el-aside>

    <el-drawer v-model="mobileMenuOpen" class="mobile-nav-drawer" direction="ltr" size="280px" :with-header="false">
      <div class="logo">
        <span class="logo-mark"><svg class="planet-mark" viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="6"/><ellipse cx="12" cy="12" rx="10" ry="3.5" transform="rotate(-35 12 12)"/><path d="M20 3v4m-2-2h4"/></svg></span>
        <div class="logo-copy"><span class="logo-title">趣学星球</span><small>运营控制台</small></div>
      </div>
      <div v-if="!userStore.userInfo" class="menu-skeleton"><el-skeleton :rows="8" animated /></div>
      <AdminNavMenu v-else :groups="visibleGroups" :active-path="route.path" @select="mobileMenuOpen = false" />
    </el-drawer>

    <el-container>
      <el-header class="header">
        <div class="header-left">
          <el-button class="collapse-btn" text circle :aria-label="isMobile ? '打开导航' : (isCollapse ? '展开导航' : '收起导航')" @click="toggleNavigation">
            <el-icon>
              <Menu v-if="isMobile" />
              <Expand v-else-if="isCollapse" />
              <Fold v-else />
            </el-icon>
          </el-button>
          <span class="workspace-label">工作台 <span aria-hidden="true">›</span></span>
          <strong class="route-title">{{ route.meta.title }}</strong>
        </div>

        <div class="header-right">
          <el-button class="search-trigger" plain aria-label="搜索后台页面" @click="openSearch">
            <el-icon><Search /></el-icon>
            <span>搜索页面</span>
            <kbd>{{ shortcutHint }}</kbd>
          </el-button>
          <el-button class="theme-trigger" plain :aria-label="darkMode ? '切换浅色模式' : '切换深色模式'" @click="toggleTheme">
            <el-icon><Sunny v-if="darkMode" /><Moon v-else /></el-icon>
          </el-button>
          <el-dropdown @command="handleCommand">
            <button type="button" class="user-info">
              <el-avatar :size="30" class="admin-avatar">{{ userInitial }}</el-avatar>
              <span class="user-name">{{ userDisplayName }}</span>
              <el-icon><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <router-view v-slot="{ Component }">
          <component :is="Component" class="page-fill" />
        </router-view>
      </el-main>
    </el-container>

    <el-dialog v-model="searchOpen" class="command-dialog" width="530px" title="搜索后台页面" append-to-body @opened="searchInput?.focus()">
      <el-input ref="searchInput" v-model="searchKeyword" size="large" clearable aria-label="页面名称或功能关键词" placeholder="输入页面名称或功能关键词" :prefix-icon="Search" @keydown.enter.prevent="openFirstResult" />
      <div class="command-results">
        <button v-for="item in searchResults" :key="item.path" type="button" @click="goToSearchResult(item.path)">
          <span>{{ item.label }}</span>
          <small>{{ item.group }}</small>
        </button>
        <AdminEmptyState v-if="searchKeyword && !searchResults.length" type="filtered" title="没有匹配页面" description="换一个页面名称或功能关键词试试。" />
      </div>
    </el-dialog>
  </el-container>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { DataLine, Reading, Trophy, Promotion, UserFilled, Setting, Search, Sunny, Moon } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import AdminEmptyState from '@/components/admin/AdminEmptyState.vue'
import AdminNavMenu, { type AdminNavGroup } from '@/components/admin/AdminNavMenu.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const isCollapse = ref(false)
const isMobile = ref(false)
const mobileMenuOpen = ref(false)
const searchOpen = ref(false)
const searchKeyword = ref('')
const searchInput = ref<{ focus: () => void }>()
const darkMode = ref(false)
const shortcutHint = /Mac|iPhone|iPad/.test(navigator.platform) ? '⌘ K' : 'Ctrl K'
const userDisplayName = computed(() => userStore.userInfo?.realName || userStore.userInfo?.nickname || '后台用户')
const userInitial = computed(() => [...userDisplayName.value][0] || '趣')

function setTheme(dark: boolean, persist = false) {
  darkMode.value = dark
  document.documentElement.classList.toggle('dark', dark)
  if (persist) localStorage.setItem('kidslearn-admin-theme', dark ? 'dark' : 'light')
}

function toggleTheme() {
  setTheme(!darkMode.value, true)
}

function openSearch() {
  if (searchOpen.value) return
  searchKeyword.value = ''
  searchOpen.value = true
}

function openFirstResult() {
  const first = searchResults.value[0]
  if (first) goToSearchResult(first.path)
}
let mediaQuery: MediaQueryList | null = null

const navGroups: AdminNavGroup[] = [
  { key: 'workspace', label: '工作台', icon: DataLine, items: [
    { label: '首页概览', path: '/dashboard', permission: 'admin:dashboard:read', keywords: ['数据', '待办', '概览'] },
    { label: '任务中心', path: '/tasks', permission: 'admin:dashboard:read', keywords: ['批量', '进度', '失败'] },
  ] },
  { key: 'content', label: '内容生产', icon: Reading, items: [
    { label: '题库管理', path: '/question-bank', permission: 'admin:question:read', keywords: ['题目', '语音', '解析'] },
    { label: '学科与关卡', path: '/content', permission: 'admin:subject:read', keywords: ['闯关', '年级', '课程'] },
    { label: '内容审核', path: '/content/audit', permission: 'admin:content:read', keywords: ['审核', 'AI预审'] },
  ] },
  { key: 'incentive', label: '激励运营', icon: Trophy, items: [
    { label: '宠物种类', path: '/pet/list', permission: 'admin:pet:read' },
    { label: '道具管理', path: '/pet/item', permission: 'admin:pet-item:read' },
    { label: '装饰管理', path: '/pet/decoration', permission: 'admin:decoration:read' },
    { label: '成就定义', path: '/achievement/list', permission: 'admin:achievement:read' },
    { label: '贴纸管理', path: '/achievement/sticker', permission: 'admin:sticker:read' },
    { label: '称号管理', path: '/achievement/title', permission: 'admin:title:read' },
  ] },
  { key: 'business', label: '活动与商业', icon: Promotion, items: [
    { label: '排行榜', path: '/ranking', permission: 'admin:dashboard:read' },
    { label: '挑战赛', path: '/challenge', permission: 'admin:challenge:read' },
    { label: '排位赛赛季', path: '/challenge/season', permission: 'admin:challenge:read' },
    { label: '订单管理', path: '/order', permission: 'admin:order:read' },
  ] },
  { key: 'access', label: '用户与权限', icon: UserFilled, items: [
    { label: '用户管理', path: '/system/user', permission: 'admin:user:read' },
    { label: '角色管理', path: '/system/role', permission: 'admin:role:read' },
  ] },
  { key: 'platform', label: '平台设置', icon: Setting, items: [
    { label: '基础配置', path: '/system/config', permission: 'admin:config:read' },
    { label: 'AI 服务', path: '/system/ai', permission: 'admin:config:read' },
    { label: '反馈语音', path: '/system/feedback-audio', permission: 'admin:config:read' },
    { label: '字典管理', path: '/system/dict', permission: 'admin:dict:read' },
    { label: '版本管理', path: '/system/version', permission: 'admin:version:read' },
    { label: '操作日志', path: '/system/log', permission: 'admin:log:read' },
  ] },
]

const visibleGroups = computed(() => navGroups
  .map(group => ({ ...group, items: group.items.filter(item => hasPerm(item.permission)) }))
  .filter(group => group.items.length > 0))

const searchableItems = computed(() => visibleGroups.value.flatMap(group => group.items.map(item => ({ ...item, group: group.label }))))
const searchResults = computed(() => {
  const keyword = searchKeyword.value.trim().toLowerCase()
  if (!keyword) return searchableItems.value.slice(0, 8)
  return searchableItems.value.filter(item => [item.label, item.group, ...(item.keywords || [])].some(value => value.toLowerCase().includes(keyword))).slice(0, 10)
})

// 权限检查函数
function hasPerm(permission: string): boolean {
  return Boolean(userStore.userInfo) && userStore.hasPermission(permission)
}

function toggleNavigation() {
  if (isMobile.value) mobileMenuOpen.value = true
  else isCollapse.value = !isCollapse.value
}

function handleMediaChange(event: MediaQueryListEvent | MediaQueryList) {
  isMobile.value = event.matches
  if (!event.matches) mobileMenuOpen.value = false
}

function handleShortcut(event: KeyboardEvent) {
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault()
    openSearch()
  }
}

function goToSearchResult(path: string) {
  searchOpen.value = false
  searchKeyword.value = ''
  router.push(path)
}

function handleCommand(command: string) {
  if (command === 'logout') {
    userStore.logout()
    router.push('/login')
  }
}

onMounted(() => {
  setTheme(localStorage.getItem('kidslearn-admin-theme') === 'dark')
  mediaQuery = window.matchMedia('(max-width: 1023px)')
  handleMediaChange(mediaQuery)
  mediaQuery.addEventListener('change', handleMediaChange)
  window.addEventListener('keydown', handleShortcut)
})

onBeforeUnmount(() => {
  document.documentElement.classList.remove('dark')
  mediaQuery?.removeEventListener('change', handleMediaChange)
  window.removeEventListener('keydown', handleShortcut)
})
</script>

<style scoped>
.admin-layout { height:100vh;height:100dvh;background:var(--admin-bg); }
.admin-layout > .el-container { min-width:0;min-height:0;flex-direction:column; }
.aside { background:var(--admin-sidebar);border-right:1px solid var(--admin-border);overflow-y:auto;transition:width .24s ease;display:flex;flex-direction:column; }
.logo { height:72px;display:flex;align-items:center;gap:10px;padding:0 16px;flex:none; }
.logo.collapsed { justify-content:center;padding:0; }
.logo-copy { display:flex;flex-direction:column;min-width:0; }
.logo-copy small { color:var(--admin-muted);font-size:11px;line-height:15px; }
.logo-mark { display:grid;place-items:center;width:37px;height:37px;flex:none;border-radius:12px;color:white;background:linear-gradient(145deg,#729cff,#385af3);box-shadow:inset 0 1px 0 #ffffff7a,0 4px 9px #3958e044; }
.planet-mark { width:23px;height:23px;fill:none;stroke:currentColor;stroke-width:1.45;stroke-linecap:round; }
.logo-title { font-size:16px;font-weight:760;color:var(--admin-text);letter-spacing:.04em; }
.aside-account { margin:auto 13px 0;padding:12px 4px;border-top:1px solid var(--admin-border);display:flex;align-items:center;gap:9px; }
.aside-account b,.aside-account small { display:block;max-width:155px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;font-size:11px;line-height:16px; }
.aside-account small,.workspace-label { color:var(--admin-muted); }
.menu-skeleton { padding:var(--space-4); }
.header { height:var(--header-height);display:flex;justify-content:space-between;align-items:center;gap:8px;padding:0 28px;flex:none;border-bottom:1px solid var(--admin-border);background:color-mix(in srgb,var(--admin-surface) 90%,transparent);backdrop-filter:blur(16px); }
.header-left,.header-right { display:flex;align-items:center;gap:9px;min-width:0; }
.header-right { flex:none; }
.workspace-label { white-space:nowrap;font-size:13px; }
.workspace-label span { margin-left:5px; }
.route-title { font-size:13px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap; }
.collapse-btn { color:var(--admin-muted); }
.collapse-btn:hover { color:var(--kl-accent);background:var(--admin-selected); }
.search-trigger,.theme-trigger { height:34px;background:var(--admin-surface);border-color:var(--admin-border);padding:0 9px;margin:0; }
.search-trigger :deep(.el-icon) { margin-right:6px; }
.search-trigger kbd { margin-left:12px;padding:0 4px;color:var(--admin-muted);font:inherit;font-size:11px;background:var(--admin-surface-soft);border:1px solid var(--admin-border);border-radius:4px; }
.user-info { display:flex;align-items:center;gap:7px;padding:4px;color:var(--admin-text);cursor:pointer;background:transparent;border:0;border-radius:var(--radius-control); }
.admin-avatar { background:var(--admin-selected);color:var(--kl-accent);border-radius:9px;font-weight:700; }
.user-name { max-width:94px;overflow:hidden;white-space:nowrap;text-overflow:ellipsis; }
.main { min-width:0;width:100%;max-width:var(--content-max-width);margin-inline:auto;padding:24px 28px;background:var(--admin-bg);overflow:hidden; }
.command-results { max-height:55vh;margin-top:var(--space-3);overflow-y:auto; }
.command-results > button { display:flex;align-items:center;justify-content:space-between;gap:8px;width:100%;padding:10px 12px;color:var(--admin-text);text-align:left;cursor:pointer;background:transparent;border:0;border-radius:var(--radius-control); }
.command-results > button:hover,.command-results > button:focus-visible { background:var(--admin-selected); }
.command-results small { color:var(--admin-muted); }
@media(max-width:1023px){.header{padding:0 17px}.main{padding:17px}}
@media(max-width:767px){.header{height:55px;padding:0 10px}.main{padding:12px;overflow:auto}.workspace-label,.search-trigger span,.search-trigger kbd,.user-name{display:none}.search-trigger :deep(.el-icon){margin:0}.page-fill{overflow:visible}}
</style>

<style>
.mobile-nav-drawer .el-drawer__body {
  padding: 0;
}

.command-dialog .el-dialog__body {
  padding-top: var(--space-4);
}
</style>

<!-- 非 scoped：页面级布局，page-fill 和 .el-card 是同一个元素 -->
<style>
/* 卡片填满 main */
.page-fill {
  height: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* 卡片 header 不收缩 */
.page-fill > .el-card__header {
  flex-shrink: 0;
}

/* 卡片 body 撑满剩余空间，内部由 JS 控制布局 */
.page-fill > .el-card__body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
</style>
