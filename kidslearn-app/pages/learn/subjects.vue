<template>
  <AppLayout theme="learn" :title="isPractice ? '选择练习学科' : '选择闯关学科'" :show-back="true" active-nav="learn">
    <view class="learn-route subjects-page">
      <view class="route-hero">
        <image class="route-art" src="/static/redesign/subject-dioramas.png" mode="aspectFill" aria-hidden="true" />
        <view class="route-copy">
          <text class="route-kicker">{{ isPractice ? '专项练习' : '闯关航线 · 01 选择学科' }}</text>
          <text class="route-title">{{ isPractice ? '今天想练哪一科？' : '选择你的学科星球' }}</text>
          <text class="route-description">题目会根据当前年级自动匹配。</text>
        </view>
      </view>

      <view class="route-heading">
        <text class="section-title">全部学科</text>
        <text v-if="!loading && !failed" class="section-note">{{ subjects.length }} 门学科</text>
      </view>
      <view v-if="loading || failed || !subjects.length" class="route-empty">
        <text>{{ loading ? '正在加载学科…' : failed ? '学科暂时加载失败' : '当前年级暂无可用学科' }}</text>
        <button v-if="failed" class="route-button" role="button" @tap="loadSubjects">重新加载</button>
      </view>
      <view v-else class="subject-grid">
        <view v-for="item in subjects" :key="item.id" class="subject-card" :class="{ 'card-locked': item.locked }"
          :style="{ '--subject-tint': item.bgColor }">
          <view class="subject-heading">
            <view class="subject-icon" aria-hidden="true"><text>{{ item.icon }}</text></view>
            <view class="subject-meta">
              <text class="subject-name">{{ item.name }}</text>
              <text class="section-note">{{ isPractice ? '专项练习' : item.levelCount + ' 个关卡' }}</text>
            </view>
          </view>
          <view v-if="!isPractice" class="subject-progress">
            <view class="progress-caption"><text>闯关进度</text><text>{{ item.progress }}%</text></view>
            <view class="route-track"><view class="route-fill" :style="{ width: item.progress + '%' }"></view></view>
          </view>
          <button class="route-button subject-action" role="button" :disabled="item.locked"
            :aria-disabled="item.locked" :aria-label="item.name + '：' + actionText(item)" @tap="goNext(item)">
            {{ actionText(item) }}<text v-if="!item.locked" aria-hidden="true">›</text>
          </button>
        </view>
      </view>
    </view>
  </AppLayout>
</template>

<script>
import { getSubjects } from '@/api/learn'
import { useUserStore } from '@/store/user'
import { useLearnStore } from '@/store/learn'
import AppLayout from '@/components/AppLayout.vue'

export default {
  components: { AppLayout },
  data() {
    return {
      isPractice: false,
      subjects: [],
      loading: true,
      failed: false,
    }
  },
  onLoad(options) {
    this.isPractice = options?.practice === 'true'
    this.loadSubjects()
  },
  methods: {
    async loadSubjects() {
      this.loading = true
      this.failed = false
      try {
        const userStore = useUserStore()
        const gradeLevelId = userStore.userInfo?.gradeLevelId || null
        const res = await getSubjects(gradeLevelId)
        if (res && Array.isArray(res)) {
          const iconMap = { 'CHINESE': '📝', 'MATH': '🔢', 'ENGLISH': '🔤', 'LOGIC': '🧩', 'SCIENCE': '🔬', 'MUSIC': '🎵' }
          const bgMap = { 'CHINESE': '#FFF0F0', 'MATH': '#E8FFF8', 'ENGLISH': '#FFFBE6', 'LOGIC': '#F0EAFF', 'SCIENCE': '#E8F8E8', 'MUSIC': '#FFF3E0' }
          this.subjects = res.map(s => ({
            ...s,
            code: s.code || s.subjectCode,
            name: s.name || s.subjectName,
            icon: iconMap[s.code || s.subjectCode] || '📚',
            bgColor: bgMap[s.code || s.subjectCode] || '#F5F5F5',
            levelCount: s.levelCount || 0,
            progress: Math.min(100, Math.max(0, Number(s.progress) || 0)),
            locked: s.locked || s.status === 0
          }))
        }
      } catch (e) {
        this.failed = true
      } finally {
        this.loading = false
      }
    },
    actionText(item) {
      return item.locked ? '暂未开放' : this.isPractice ? '开始训练' : '查看关卡'
    },
    goNext(item) {
      if (item.locked) return
      const learnStore = useLearnStore()
      learnStore.setSubject(item)
      if (this.isPractice) {
        // 跳转到练习模式选择页（顺序练习/随机练习/模拟考试）
        uni.navigateTo({ url: `/pages/learn/practice/index?subjectId=${item.id}&subjectName=${encodeURIComponent(item.name)}` })
      } else {
        uni.navigateTo({ url: `/pages/learn/levels?subjectId=${item.id}&subjectName=${encodeURIComponent(item.name)}` })
      }
    },
  },
}
</script>

<style lang="scss" scoped>
@import "@/styles/learn-route.scss";
.subject-grid { display: grid; grid-template-columns: repeat(3,minmax(0,1fr)); gap: 14px; }
.subject-card { display: flex; flex-direction: column; gap: 14px; min-width: 0; padding: 17px; border: 1px solid #dce6f5; border-radius: 19px; background: linear-gradient(145deg,var(--subject-tint),#fff 70%); box-shadow: 0 5px 18px rgba(42,66,92,.06); }
.subject-heading { display: flex; align-items: center; gap: 11px; }
.subject-icon { display:flex; align-items:center; justify-content:center; flex: 0 0 46px; height: 46px; border-radius: 14px; background: #ffffffd9; font-size: 23px; }
.subject-meta { display:flex; flex-direction:column; gap: 3px; min-width:0; }
.subject-name { color:#243952; font-size:21px; font-weight:850; overflow-wrap:anywhere; }
.subject-progress { display:flex; flex-direction:column; gap: 6px; }
.progress-caption { display:flex; justify-content:space-between; gap: 4px; color:#4d6178; font-size:12px; font-weight:700; }
.subject-action { width: 100%; margin-top: auto; justify-content: space-between; }
@media (max-width: 950px) { .subject-grid { grid-template-columns: repeat(2,minmax(0,1fr)); } }
@media (max-width: 520px) {
  .subject-grid { gap: 9px; }
  .subject-card { padding: 10px; gap: 10px; border-radius: 15px; }
  .subject-icon { flex-basis: 34px; height: 34px; font-size: 17px; }
  .subject-heading { gap: 7px; }
  .subject-name { font-size: 17px; }
}
</style>
