<template>
  <AppLayout theme="learn" title="关卡列表" :show-back="true" active-nav="learn">
    <view class="learn-route levels-content">
      <view class="route-hero level-hero">
        <image class="route-art" src="/static/redesign/mission-island.png" mode="aspectFill" aria-hidden="true" />
        <view class="route-copy">
          <text class="route-kicker">闯关航线 · 02 挑选关卡</text>
          <text class="route-title">{{ subjectName }}闯关</text>
          <text v-if="totalLevels" class="route-description">已完成 {{ completedLevels }} / {{ totalLevels }} 关</text>
          <button v-if="nextLevel" class="route-button continue-button" role="button" @tap="startQuiz(nextLevel)">
            {{ completedLevels ? '继续闯关' : '开始闯关' }} · 第 {{ nextLevel.num }} 关
          </button>
          <text v-else-if="totalLevels && completedLevels === totalLevels" class="route-description">全部通关，也可以重玩拿满星。</text>
        </view>
      </view>

      <view v-if="!units.length" class="route-empty">
        <text>{{ loading ? '正在加载关卡…' : failed ? '关卡暂时加载失败' : '当前年级暂无关卡' }}</text>
        <button v-if="failed" class="route-button" role="button" @tap="loadLevels">重新加载</button>
      </view>
      <view v-for="unit in units" :key="unit.id" class="unit-section">
        <view class="route-heading">
          <text class="section-title">{{ unit.name }}</text>
          <text class="section-note">{{ unit.completed }} / {{ unit.total }} 已完成</text>
        </view>
        <view class="route-track" aria-hidden="true"><view class="route-fill" :style="{ width: unit.completed / unit.total * 100 + '%' }"></view></view>
        <view class="level-grid">
          <button v-for="level in unit.levels" :key="level.id" class="level-card" role="button"
            :class="level.status" :disabled="level.status === 'locked'" :aria-disabled="level.status === 'locked'"
            :aria-label="'第 ' + level.num + ' 关，' + statusText(level) + '，' + level.stars + ' 星'" @tap="startQuiz(level)">
            <text class="level-number">{{ String(level.num).padStart(2, '0') }}</text>
            <text class="level-name">{{ level.name }}</text>
            <view class="level-stars" aria-hidden="true"><text v-for="n in 3" :key="n" :class="{ filled: n <= level.stars }">{{ n <= level.stars ? '★' : '☆' }}</text></view>
            <text class="level-status">{{ statusText(level) }}</text>
          </button>
        </view>
      </view>
    </view>
  </AppLayout>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow, onLoad } from '@dcloudio/uni-app'
import AppLayout from '@/components/AppLayout.vue'
import { useLearnStore } from '@/store/learn'
import { useUserStore } from '@/store/user'
import { getLevels } from '@/api/learn'
import { getUserInfo } from '@/api/user'

const learnStore = useLearnStore()
const userStore = useUserStore()
const subjectName = ref(learnStore.currentSubject?.name || '学科')
const pageSubjectId = ref(null)
const pageGradeLevelId = ref(null)

const units = ref([])
const loading = ref(true)
const failed = ref(false)
const allLevels = computed(() => units.value.flatMap(unit => unit.levels))
const totalLevels = computed(() => allLevels.value.length)
const completedLevels = computed(() => allLevels.value.filter(level => level.status === 'completed').length)
const nextLevel = computed(() => allLevels.value.find(level => level.status === 'current'))

onLoad((query) => {
  pageSubjectId.value = query.subjectId || null
  pageGradeLevelId.value = query.gradeLevelId || null
  if (query.subjectName) {
    try { subjectName.value = decodeURIComponent(query.subjectName) }
    catch { subjectName.value = query.subjectName }
  }
})

async function loadLevels() {
  const subjectId = pageSubjectId.value || learnStore.currentSubject?.id
  failed.value = false
  if (!subjectId) {
    loading.value = false
    return
  }
  if (subjectId) {
    try {
      const gradeLevelId = pageGradeLevelId.value || userStore.userInfo?.gradeLevelId || null
      const res = await getLevels(subjectId, gradeLevelId)
      units.value = []
      if (Array.isArray(res) && res.length > 0) {
        const levelList = res.map(l => ({
          id: l.id,
          num: l.levelNum || l.id,
          name: l.levelName || `第${l.levelNum}关`,
          stars: Math.min(3, Math.max(0, Number(l.myStars) || 0)),
          status: l.isPassed ? 'completed'
            : l.isUnlock ? 'current'
            : 'locked'
        }))

        // 每5个为一组
        const unitSize = 5
        const groupedUnits = []
        for (let i = 0; i < levelList.length; i += unitSize) {
          const chunk = levelList.slice(i, i + unitSize)
          const unitNum = Math.floor(i / unitSize) + 1
          const completed = chunk.filter(l => l.status === 'completed').length
          groupedUnits.push({
            id: unitNum,
            name: `第${['一','二','三','四','五','六','七','八'][unitNum - 1] || unitNum}单元`,
            completed,
            total: chunk.length,
            levels: chunk
          })
        }
        if (groupedUnits.length > 0) {
          units.value = groupedUnits
        }
      }
    } catch (e) {
      units.value = []
      failed.value = true
    } finally {
      loading.value = false
    }
  }
}

function statusText(level) {
  const map = { completed: '已完成', current: '可挑战', locked: '未解锁' }
  return map[level.status] || ''
}

function startQuiz(level) {
  if (level.status === 'locked') return
  learnStore.setLevel(level)
  const gradeLevelId = pageGradeLevelId.value || userStore.userInfo?.gradeLevelId || ''
  uni.navigateTo({ url: `/pages/learn/quiz?levelId=${level.id}&gradeLevelId=${gradeLevelId}` })
}

// 返回时刷新关卡数据和用户信息
onShow(async () => {
  loadLevels()
  try {
    const info = await getUserInfo()
    if (info) userStore.setUserInfo(info)
  } catch (e) { console.log('刷新用户信息失败') }
})
</script>

<style lang="scss" scoped>
@import "@/styles/learn-route.scss";
.level-hero { min-height: 184px; }
.level-hero .route-art { width: 63%; }
.continue-button { margin-top: 3px; }
.unit-section { display:flex; flex-direction:column; gap: 10px; background:#fff; border:1px solid #dce6f5; border-radius: 21px; padding: 17px; }
.level-grid { display:grid; grid-template-columns:repeat(5,minmax(0,1fr)); gap: 10px; }
.level-card { display:flex; flex-direction:column; align-items:flex-start; justify-content:space-between; gap:6px; min-width:0; width:100%; margin:0; min-height:135px; padding:12px; border:1px solid #dce7f4; border-radius:16px; color:#263b54; background:#f5f8fc; font-size:13px; line-height:1.3; text-align:left; cursor:pointer; }
.level-card::after { border:0; }
.level-card:focus-visible { outline: 2px solid #204b99; outline-offset: 2px; }
.level-card.completed { background:#ebf8f3; border-color:#bcded2; color:#235c4d; }
.level-card.current { background:#edf4ff; border-color:#688fd2; box-shadow: inset 0 0 0 1px #688fd2; color:#254e94; }
.level-card.locked[disabled] { background:#f2f5f8; color:#53657a; cursor:default; }
.level-number { font-size:25px; font-weight:850; font-variant-numeric:tabular-nums; }
.level-name { max-width:100%; font-weight:750; overflow-wrap:anywhere; }
.level-stars { display:flex; gap:2px; color:#5a6878; font-size:16px; }
.level-stars .filled { color:#8b570a; }
.level-status { font-size:11px; font-weight:750; background:#ffffffdc; border-radius:999px; padding:4px 7px; }
@media (max-width: 950px) { .level-grid { grid-template-columns:repeat(3,minmax(0,1fr)); } }
@media (max-width: 420px) { .level-grid { grid-template-columns:repeat(2,minmax(0,1fr)); gap:8px; } .unit-section { padding:12px; } .level-card { min-height:114px; } }
</style>
