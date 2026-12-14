<template>
  <div v-loading="loading" class="dashboard">
    <section class="dashboard-hero">
      <div class="hero-copy">
        <p class="eyebrow">✧ &nbsp; LEARNING OPERATIONS</p>
        <h1>学习运营总览</h1>
        <p>从学习趋势到内容待办，决定今天先处理什么。</p>
        <span><el-icon><Clock /></el-icon>{{ currentDate }}</span>
      </div>
      <svg class="planet" viewBox="0 0 520 220" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><defs><radialGradient id="kl-dash-planet" cx="32%" cy="24%" r="80%"><stop stop-color="#cadcff"/><stop offset=".28" stop-color="#94b5ff"/><stop offset=".63" stop-color="#6086fb"/><stop offset="1" stop-color="#364bc7"/></radialGradient><linearGradient id="kl-dash-arc"><stop stop-color="#b6d9ff" stop-opacity=".12"/><stop offset=".6" stop-color="#e2edff" stop-opacity=".9"/><stop offset="1" stop-color="#d2dfff" stop-opacity=".15"/></linearGradient><clipPath id="kl-dash-clip"><circle cx="321" cy="114" r="79"/></clipPath></defs><g fill="none" stroke="#d9e3ff" opacity=".25"><ellipse cx="321" cy="114" rx="175" ry="52" transform="rotate(-19 321 114)"/><ellipse cx="321" cy="114" rx="192" ry="66" transform="rotate(-19 321 114)"/></g><g fill="#fff" opacity=".76"><circle cx="154" cy="79" r="2"/><circle cx="442" cy="31" r="2"/><circle cx="461" cy="139" r="1.8"/><circle cx="233" cy="187" r="2"/><circle cx="365" cy="14" r="1.5"/><circle cx="141" cy="169" r="1.1"/><path d="M410 47v14m-7-7h14M207 48v9m-4.5-4.5h9" stroke="#fff"/></g><circle cx="321" cy="114" r="79" fill="url(#kl-dash-planet)"/><g clip-path="url(#kl-dash-clip)" fill="none"><path d="M221 94q63 10 101-12t102-3M215 116q67 21 111-7t108-3M221 144q64 7 101-11t104-5M224 164q51 13 107-14t102-2" stroke="#cedbff" stroke-opacity=".35" stroke-width="10"/><path d="M221 77q58 19 109-12t84-14M214 152q68 19 101-6t121-1" stroke="#eef5ff" opacity=".36" stroke-width="4"/></g><path d="M146 153c20 29 114 17 203-16 63-24 118-54 126-75" stroke="url(#kl-dash-arc)" stroke-width="3" fill="none"/><path d="M155 161c25 23 112 15 204-20 64-25 117-57 119-75" stroke="url(#kl-dash-arc)" opacity=".6" fill="none"/><circle cx="469" cy="66" r="4" fill="#f1f6ff"/><circle cx="469" cy="66" r="9" fill="#f1f6ff" opacity=".19"/></svg>
    </section>

    <div class="overview-heading">
      <div><h2>关键指标</h2><span v-if="lastUpdated" role="status">更新于 {{ lastUpdated }}</span></div>
      <el-button plain :loading="loading" @click="fetchStats"><el-icon><Refresh /></el-icon>刷新</el-button>
    </div>

    <el-alert v-if="loadError" title="概览数据暂时不可用" :description="loadError" type="warning" show-icon :closable="false" />

    <section class="metric-grid" aria-label="关键指标">
      <article v-for="metric in summaryMetrics" :key="metric.key" class="metric-card" :class="'tone-'+metric.tone">
        <div class="metric-topline"><span class="metric-icon"><el-icon><component :is="metricIcons[metric.tone]" /></el-icon></span>{{ metric.label }} <small>{{ metric.badge }}</small></div>
        <div class="metric-value">{{ metric.value }}</div>
        <p>{{ metric.note }}</p>
      </article>
    </section>

    <section class="dashboard-grid">
      <article class="panel trend-panel">
        <div class="panel-header trend-heading">
          <div><h2>学习趋势</h2><p>近 7 天 · 切换指标查看每日数据</p></div>
          <div class="track-tabs" role="group" aria-label="学习趋势指标">
            <button v-for="series in seriesOptions" :key="series.key" type="button" :aria-pressed="series.key === metricKey" @click="metricKey = series.key">{{ series.label }}</button>
          </div>
        </div>
        <template v-if="points.length">
          <svg class="trend-chart" viewBox="0 0 660 178" role="group" aria-label="互动式学习趋势折线图">
            <defs><linearGradient id="kl-trend-fill" x1="0%" y1="0%" x2="0%" y2="100%"><stop stop-color="#6c96ff" stop-opacity=".31"/><stop offset="1" stop-color="#6c96ff" stop-opacity=".015"/></linearGradient></defs>
            <g v-for="tick in ticks" :key="tick.value">
              <line class="chart-grid" x1="67" x2="632" :y1="tick.y" :y2="tick.y" />
              <text x="59" :y="tick.y+4" text-anchor="end">{{ shortMetric(tick.value) }}</text>
            </g>
            <path v-if="points.length > 1" :d="areaPath" fill="url(#kl-trend-fill)" />
            <path :d="linePath" class="chart-line" />
            <g v-for="(point,index) in points" :key="index" tabindex="0" role="button" :aria-label="point.day+' '+seriesTitle+' '+displayValue(point.value)" :aria-pressed="index === currentPoint"
              @click="selectedPoint = index" @keydown.enter.prevent="selectedPoint = index" @keydown.space.prevent="selectedPoint = index">
              <circle :cx="point.x" :cy="point.y" r="13" fill="transparent" />
              <circle class="chart-marker" :cx="point.x" :cy="point.y" :r="index === currentPoint ? 5 : 3" />
              <text :x="point.x" y="165" text-anchor="middle">{{ point.day }}</text>
            </g>
          </svg>
          <div class="chart-caption"><span>每日统计</span><strong aria-live="polite">{{ points[currentPoint]?.day }} · {{ displayValue(points[currentPoint]?.value) }}</strong></div>
        </template>
        <p v-else class="empty-panel">{{ loading ? '正在加载学习趋势…' : (loadError ? '趋势暂不可用' : '暂无趋势数据') }}</p>
      </article>

      <article class="panel">
        <div class="panel-header"><div><h2>待办与快捷入口</h2><p>直接跳到对应的业务页面</p></div></div>
        <div class="todo-list">
          <button v-for="todo in allowedTodos" :key="todo.label" type="button" class="todo-item" @click="router.push(todo.path)">
            <span class="todo-leading"><span class="todo-icon"><el-icon><List /></el-icon></span>{{ todo.label }}</span><b :class="{ warning: todo.level === 'danger' && todo.count > 0 }">{{ formatNumber(todo.count) }}</b><el-icon class="todo-arrow"><ArrowRight /></el-icon>
          </button>
          <p v-if="!allowedTodos.length" class="empty-panel small">{{ loading ? '正在加载…' : (loadError ? '待办暂不可用' : '当前无可查看的待办') }}</p>
        </div>
        <div v-if="allowedShortcuts.length" class="shortcut-grid"><el-button v-for="shortcut in allowedShortcuts" :key="shortcut.path" plain @click="router.push(shortcut.path)">{{ shortcut.label }}</el-button></div>
      </article>

      <article class="panel">
        <div class="panel-header"><div><h2>学习漏斗</h2><p>从注册到持续学习</p></div></div>
        <div v-if="funnelData.length" class="progress-list">
          <div v-for="item in funnelData" :key="item.label" class="progress-row">
            <span>{{ item.label }}</span><span class="progress-track"><i :style="{ width: safePercent(item.rate)+'%' }"></i></span><b>{{ item.rate }}%</b><small>{{ formatNumber(item.count) ?? '—' }} 人</small>
          </div>
        </div><p v-else class="empty-panel small">暂无数据</p>
      </article>

      <article class="panel">
        <div class="panel-header"><div><h2>学科表现</h2><p>近 7 天闯关占比</p></div></div>
        <div v-if="subjectPerformance.length" class="progress-list">
          <div v-for="item in subjectPerformance" :key="item.name" class="progress-row">
            <span>{{ item.name }}</span><span class="progress-track"><i :style="{ width: safePercent(item.value)+'%' }"></i></span><b>{{ item.value }}%</b>
          </div>
        </div><p v-else class="empty-panel small">暂无数据</p>
      </article>
      <article class="panel">
        <div class="panel-header"><div><h2>内容健康度</h2><p>题库和关卡供给状态</p></div></div>
        <div v-if="contentHealth.length" class="progress-list">
          <div v-for="item in contentHealth" :key="item.label" class="progress-row">
            <span :title="item.desc">{{ item.label }}</span><span class="progress-track"><i :style="{ width: safePercent(item.value)+'%' }"></i></span><b>{{ item.value }}%</b><small>{{ item.desc }}</small>
          </div>
        </div><p v-else class="empty-panel small">暂无数据</p>
      </article>
      <article class="panel">
        <div class="panel-header"><div><h2>最近动态</h2><p>内容与系统变更</p></div></div>
        <ul v-if="recentActivities.length" class="activity-list"><li v-for="(activity,i) in recentActivities" :key="i"><time>{{ activity.time }}</time><strong>{{ activity.title }}</strong><small>{{ activity.desc }}</small></li></ul><p v-else class="empty-panel small">暂无动态</p>
      </article>
    </section>
  </div>
</template>
<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getDashboardStats } from '@/api/request'
import { useUserStore } from '@/stores/user'
import { User, DataLine, CircleCheck, Reading, ShoppingBag, List, Clock, Refresh, ArrowRight } from '@element-plus/icons-vue'

type MetricTone = 'coral' | 'teal' | 'gold' | 'blue' | 'violet' | 'red'

type SummaryMetric = {
  key: string
  label: string
  value: string
  badge: string
  note: string
  tone: MetricTone
}

type TrendPoint = {
  day: string
  answers: number
  active: number
  finish: number
}

type FunnelPoint = {
  label: string
  rate: number
  count: number | string
  color: string
}

type ProgressPoint = {
  name: string
  value: number
  count?: number
  color: string
}

type HealthPoint = {
  label: string
  desc: string
  value: number
  color: string
}

type TodoPoint = {
  label: string
  count: number
  level: string
  path?: string
}

type ActivityPoint = {
  time: string
  title: string
  desc: string
}

const router = useRouter()
const loading = ref(false)
const loadError = ref('')
const lastUpdated = ref('')
const userStore = useUserStore()
const currentDate = new Intl.DateTimeFormat('zh-CN', { month: 'long', day: 'numeric', weekday: 'short' }).format(new Date())
const metricIcons = { coral: User, teal: DataLine, gold: CircleCheck, blue: Reading, violet: ShoppingBag, red: List }

const summaryMetrics = ref<SummaryMetric[]>([
  { key: 'totalUsers', label: '注册用户', value: '—', badge: '实时', note: '累计注册普通账号', tone: 'coral' },
  { key: 'todayActiveUsers', label: '今日活跃', value: '—', badge: '今日', note: '今日有学习统计的用户', tone: 'teal' },
  { key: 'completionRate', label: '闯关完成率', value: '—', badge: '近 7 天', note: '学习记录通过率', tone: 'gold' },
  { key: 'totalQuestions', label: '题目总量', value: '—', badge: '实时', note: '题库题目供给', tone: 'blue' },
  { key: 'totalOrders', label: '订单数量', value: '—', badge: '实时', note: '订阅和会员订单', tone: 'violet' },
  { key: 'pendingItems', label: '待处理', value: '—', badge: '需关注', note: '异常、审核与反馈合计', tone: 'red' },
])

const trendData = ref<TrendPoint[]>([])
const funnelData = ref<FunnelPoint[]>([])
const subjectPerformance = ref<ProgressPoint[]>([])
const contentHealth = ref<HealthPoint[]>([])
const todos = ref<TodoPoint[]>([])

const shortcuts = [
  { label: '新增题目', path: '/question-bank/new', permission: 'admin:question:read' },
  { label: '关卡管理', path: '/content', permission: 'admin:subject:read' },
  { label: '用户管理', path: '/system/user', permission: 'admin:user:read' },
  { label: '版本管理', path: '/system/version', permission: 'admin:version:read' },
]
const allowedShortcuts = computed(() => shortcuts.filter(item => userStore.hasPermission(item.permission)))
const todoRoutes = [
  { match: /审核/, path: '/content/audit', permission: 'admin:content:read' },
  { match: /题/, path: '/question-bank', permission: 'admin:question:read' },
  { match: /关卡/, path: '/content', permission: 'admin:subject:read' },
  { match: /订单/, path: '/order', permission: 'admin:order:read' },
  { match: /版本/, path: '/system/version', permission: 'admin:version:read' },
]
const allowedTodos = computed(() => todos.value.flatMap(todo => {
  const link = todoRoutes.find(item => item.match.test(todo.label))
  return link && userStore.hasPermission(link.permission) ? [{ ...todo, path: link.path }] : []
}))
const recentActivities = ref<ActivityPoint[]>([])
const seriesOptions = [{key:'answers',label:'答题数'}, {key:'active',label:'活跃用户'}, {key:'finish',label:'完成率'}] as const
const metricKey = ref<(typeof seriesOptions)[number]['key']>('answers')
const seriesTitle = computed(() => seriesOptions.find(i=>i.key===metricKey.value)?.label ?? '')
const selectedPoint = ref<number | null>(null)
const currentPoint = computed(() => Math.min(selectedPoint.value ?? Math.max(0, points.value.length-1), Math.max(0, points.value.length-1)))
const ceiling = computed(() => {
  if (metricKey.value === 'finish') return 100
  const max = Math.max(1, ...trendData.value.map(i=>Number(i[metricKey.value]) || 0))
  const step = Math.pow(10, Math.floor(Math.log10(max)))
  return Math.max(4, Math.ceil(max/step) * step)
})
const points = computed(() => trendData.value.map((item,index,all) => {
  const value = Math.max(0, Number(item[metricKey.value]) || 0)
  return { day:item.day, value, x:all.length === 1 ? 350 : 70 + index*558/(all.length-1), y:138-Math.min(1,value/ceiling.value)*116 }
}))
const ticks = computed(() => Array.from({length:5},(_,i)=>({value:ceiling.value*i/4,y:138-i*29})))
const linePath = computed(() => points.value.map((p,i)=>(i?'L':'M') + p.x + ',' + p.y).join(' '))
const areaPath = computed(() => {
  const first=points.value[0], last=points.value[points.value.length-1]
  return first && last ? linePath.value + ' L'+last.x+',138 L'+first.x+',138 Z' : ''
})
const displayValue = (value?: number) => value === undefined ? '—' : value.toLocaleString('zh-CN') + (metricKey.value === 'finish' ? '%' : '')
const shortMetric = (value: number) => metricKey.value === 'finish' ? value+'%' : Intl.NumberFormat('zh-CN', { notation:'compact', maximumFractionDigits:1 }).format(value)
const safePercent = (value: number) => Math.max(0, Math.min(100, Number(value) || 0))

function formatNumber(value: unknown) {
  if (typeof value === 'number') return value.toLocaleString('zh-CN')
  if (typeof value === 'string' && value.trim()) return value
  return null
}

function setMetricValue(key: string, value: unknown) {
  const formatted = formatNumber(value)
  if (!formatted) return

  const metric = summaryMetrics.value.find(item => item.key === key)
  if (metric) metric.value = formatted
}

function setPercentMetricValue(key: string, value: unknown) {
  const metric = summaryMetrics.value.find(item => item.key === key)
  if (metric && typeof value === 'number') metric.value = `${value}%`
}

function hydrateList<T>(value: unknown, fallback: T[] = []) {
  return Array.isArray(value) ? value as T[] : fallback
}

async function fetchStats() {
  if (loading.value) return
  loading.value = true
  loadError.value = ''
  try {
    const res = await getDashboardStats()
    if (res.code === 200 && res.data) {
      setMetricValue('totalUsers', res.data.totalUsers)
      setMetricValue('todayActiveUsers', res.data.todayActiveUsers)
      setPercentMetricValue('completionRate', res.data.completionRate)
      setMetricValue('totalQuestions', res.data.totalQuestions)
      setMetricValue('totalOrders', res.data.totalOrders)
      setMetricValue('pendingItems', res.data.pendingItems)
      trendData.value = hydrateList<TrendPoint>(res.data.trendData)
      funnelData.value = hydrateList<FunnelPoint>(res.data.funnelData)
      subjectPerformance.value = hydrateList<ProgressPoint>(res.data.subjectPerformance)
      contentHealth.value = hydrateList<HealthPoint>(res.data.contentHealth)
      todos.value = hydrateList<TodoPoint>(res.data.todos)
      recentActivities.value = hydrateList<ActivityPoint>(res.data.recentActivities)
      lastUpdated.value = new Date().toLocaleTimeString('zh-CN', { hour12: false, hour: '2-digit', minute: '2-digit' })
    } else {
      loadError.value = res.msg || '服务返回异常，页面保留最近一次成功数据。'
    }
  } catch {
    loadError.value = '网络或服务异常，页面保留最近一次成功数据。'
  } finally {
    loading.value = false
  }
}

onMounted(() => fetchStats())
</script>
<style scoped>
.dashboard { display:flex;flex-direction:column;gap:15px;height:100%;overflow:auto;min-width:0;padding:0 2px 8px; }
.dashboard-hero { position:relative;isolation:isolate;flex:none;min-height:183px;overflow:hidden;border-radius:22px;background:linear-gradient(108deg,#19387e,#2d51bf 60%,#5676ee);color:#fff;padding:23px 27px;box-shadow:0 8px 20px #325bc425; }
.hero-copy { position:relative;z-index:1; }
.hero-copy .eyebrow { color:#e1eaff;font-size:11px;letter-spacing:.14em;font-weight:650; }
.hero-copy h1 { margin:6px 0 6px;font-size:clamp(26px,3.1vw,40px);line-height:1.2;letter-spacing:-.04em; }
.hero-copy p { font-size:13px;color:#eef2ff; }
.hero-copy span { display:inline-flex;align-items:center;gap:6px;margin-top:13px;padding:2px 8px;border-radius:8px;border:1px solid #ffffff69;background:#ffffff19;font-size:11px; }
.planet { position:absolute;inset:0 0 0 auto;width:48%;height:100%;z-index:-1; }
.overview-heading,.overview-heading > div { display:flex;align-items:center;gap:8px; }
.overview-heading { justify-content:space-between;margin-top:3px;flex:none; }
.overview-heading h2,.panel h2 { font-size:17px;line-height:1.3;letter-spacing:-.022em; }
.overview-heading span { color:var(--admin-muted);font-size:11px; }
.overview-heading button { min-height:34px;height:34px; }
.overview-heading button .el-icon { margin-right:5px; }
.metric-grid { display:grid;grid-template-columns:repeat(6,minmax(0,1fr));gap:11px;flex:none; }
.metric-card,.panel { border:1px solid var(--admin-border);border-radius:var(--radius-card);background:var(--admin-surface);box-shadow:var(--admin-shadow);min-width:0; }
.metric-card { padding:13px; }
.metric-topline { display:flex;align-items:center;gap:6px;color:var(--admin-muted);font-size:12px; }
.metric-icon,.todo-icon { display:inline-grid;place-items:center;width:25px;height:25px;flex:none;border-radius:8px;color:var(--kl-accent);background:var(--admin-selected); }
.metric-topline small { margin-left:auto;font-size:10px;white-space:nowrap; }
.metric-value { font-size:clamp(22px,2.15vw,32px);font-weight:780;letter-spacing:-.04em;line-height:1.2;margin:10px 0 4px;font-variant-numeric:tabular-nums; }
.metric-card p,.panel p { color:var(--admin-muted);font-size:11px;line-height:1.55; }
.dashboard-grid { display:grid;grid-template-columns:minmax(0,1.8fr) minmax(285px,1fr);gap:14px;align-items:stretch; }
.panel { padding:16px; }
.panel-header { display:flex;justify-content:space-between;align-items:flex-start;gap:8px;margin-bottom:12px; }
.panel-header p { margin-top:4px; }
.track-tabs { display:flex;align-items:center;gap:2px;white-space:nowrap;background:var(--admin-surface-soft);border:1px solid var(--admin-border);border-radius:9px;padding:2px; }
.track-tabs button { border:0;background:transparent;color:var(--admin-muted);border-radius:6px;padding:4px 7px;cursor:pointer;font-size:11px; }
.track-tabs button[aria-pressed=true] { background:var(--admin-surface);color:var(--admin-text);box-shadow:0 1px 3px #10192d30;font-weight:680; }
.trend-chart { width:100%;display:block;height:200px;overflow:visible; }
.trend-chart text { fill:var(--admin-muted);font-size:12px; }
.chart-grid { stroke:var(--admin-border); }
.chart-line { fill:none;stroke:var(--kl-accent);stroke-width:3;stroke-linejoin:round; }
.chart-marker { fill:var(--admin-surface);stroke:var(--kl-accent);stroke-width:2; }
.trend-chart g[tabindex] { cursor:pointer; }
.trend-chart g[tabindex]:focus-visible { outline:none; }
.trend-chart g[tabindex]:focus-visible .chart-marker { stroke-width:4; }
.chart-caption { display:flex;justify-content:space-between;color:var(--admin-muted);font-size:11px; }
.chart-caption strong { color:var(--admin-text); }
.todo-list { display:grid; }
.todo-item { display:flex;align-items:center;gap:7px;width:100%;text-align:left;padding:9px 3px;background:none;border:0;border-bottom:1px solid var(--admin-border);color:var(--admin-text);cursor:pointer;font-size:12px; }
.todo-item:hover { background:var(--admin-selected); }
.todo-leading { display:flex;align-items:center;gap:8px; }
.todo-item b { margin-left:auto;padding:0 7px;border-radius:7px;background:var(--admin-selected);color:var(--kl-accent); }
.todo-item b.warning { background:var(--color-warning-50);color:var(--color-warning-700); }
.todo-arrow { color:var(--admin-muted); }
.shortcut-grid { display:flex;flex-wrap:wrap;gap:6px;margin-top:10px; }
.shortcut-grid .el-button { margin:0;height:31px;min-height:31px;padding:0 8px;font-size:11px; }
.progress-list { display:grid;gap:9px; }
.progress-row { display:grid;grid-template-columns:minmax(76px,auto) minmax(40px,1fr) 40px;align-items:center;gap:4px 11px;font-size:12px; }
.progress-track { height:7px;border-radius:8px;overflow:hidden;background:var(--admin-surface-soft); }
.progress-track i { display:block;height:100%;border-radius:8px;background:linear-gradient(90deg,#789eff,#4d63f4); }
.progress-row small { grid-column:1/-1;color:var(--admin-muted); }
.progress-row b { text-align:right; }
.activity-list { list-style:none;display:grid;gap:8px; }
.activity-list li { display:grid;grid-template-columns:auto 1fr;gap:2px 8px;padding-bottom:6px;border-bottom:1px solid var(--admin-border);font-size:12px;overflow-wrap:anywhere; }
.activity-list time,.activity-list small { color:var(--admin-muted); }
.activity-list small { grid-column:1/-1; }
.empty-panel { padding:43px 8px;text-align:center; }
.empty-panel.small { padding:12px 3px; }
@media(max-width:1320px){.metric-grid{grid-template-columns:repeat(3,minmax(0,1fr))}.metric-card{padding:10px 12px}.metric-value{margin-top:6px}}
@media(max-width:850px){.dashboard-grid{grid-template-columns:1fr}}
@media(max-width:560px){.metric-grid{grid-template-columns:repeat(2,minmax(0,1fr));gap:7px}.metric-topline small{display:none}.dashboard{gap:11px;padding:0}.dashboard-hero{min-height:150px;padding:16px}.hero-copy p{max-width:69%}.planet{width:53%;opacity:.75}.panel{padding:11px}.trend-heading{flex-wrap:wrap}.trend-chart{height:auto;min-height:92px}}
</style>
