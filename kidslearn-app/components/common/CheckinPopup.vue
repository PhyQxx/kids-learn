<template>
  <view v-if="visible" class="checkin-mask" @tap.self="close">
    <view class="checkin-popup animate-pop-in" role="dialog" aria-modal="true" aria-label="每日签到" @keydown.esc.stop="close">
      <view class="checkin-hero">
        <image class="hero-art" src="/static/redesign/checkin-island.png" mode="aspectFill" aria-hidden="true" />
        <view class="hero-wash" aria-hidden="true"></view>
        <view class="hero-copy">
          <text class="hero-tag">✦ 星球签到</text>
          <text class="checkin-title">每日签到</text>
          <text class="hero-description">{{ checkedIn ? '今天的签到任务已完成' : '点亮今天，领取探索奖励' }}</text>
        </view>
        <button class="checkin-close" role="button" tabindex="0" aria-label="关闭每日签到" @tap="close" @keydown.enter.prevent="close" @keydown.space.prevent="close">×</button>
      </view>

      <view class="checkin-body">
        <view class="progress-heading">
          <view class="progress-copy">
            <text class="progress-title">7 天签到奖励</text>
            <text class="progress-hint">下方为金币奖励，第 7 天最多</text>
          </view>
          <view class="streak-chip">
            <text>连续签到</text>
            <text class="streak-num">{{ completedStreak }} 天</text>
          </view>
        </view>

        <view class="checkin-grid">
          <view
            v-for="d in weekDays"
            :key="d.day"
            class="checkin-day"
            :class="{ 'day-done': d.done, 'day-today': d.isToday, 'day-final': d.day === 7 }"
          >
            <text class="day-label">第 {{ d.day }} 天</text>
            <view class="day-icon" aria-hidden="true">
              <text>{{ d.done ? '✓' : d.day === 7 ? '✦' : '◈' }}</text>
            </view>
            <text class="day-reward">+{{ d.gold }}</text>
            <text class="day-status">{{ d.done ? '已签到' : d.isToday ? '今天' : '待解锁' }}</text>
          </view>
        </view>

        <view v-if="!checkedIn" class="claim-area">
          <view class="reward-caption">
            <text>今日可领</text>
            <view class="reward-values">
              <text class="reward-gold">金币 +{{ nextGold }}</text>
              <text class="reward-exp">经验 +{{ nextExp }}</text>
            </view>
          </view>
          <button class="checkin-action" role="button" :tabindex="loading ? -1 : 0" :aria-disabled="loading" :disabled="loading" :loading="loading" @tap="doCheckin" @keydown.enter.prevent="doCheckin" @keydown.space.prevent="doCheckin">
            {{ loading ? '签到中…' : '立即签到' }}
          </button>
        </view>

        <view v-else class="claim-area">
          <view class="checked-tip" aria-live="polite">
            <text class="checked-icon" aria-hidden="true">✓</text>
            <view class="checked-copy">
              <text class="checked-title">今日已签到</text>
              <text class="checked-caption">奖励已到账，明天再来点亮下一天</text>
            </view>
          </view>
          <button
            v-if="canMakeup"
            class="makeup-btn"
            role="button"
            :tabindex="makeupLoading ? -1 : 0"
            :aria-disabled="makeupLoading"
            :loading="makeupLoading"
            :disabled="makeupLoading"
            @tap="doMakeup"
            @keydown.enter.prevent="doMakeup"
            @keydown.space.prevent="doMakeup"
          >
            补签昨日 · 消耗 20 金币
          </button>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'
import { getCheckinStatus, postCheckin, makeupCheckin } from '@/api/learn'

const emit = defineEmits(['close'])

const props = defineProps({
  autoCloseIfDone: { type: Boolean, default: false }
})

const visible = ref(false)
const loading = ref(false)
const checkedIn = ref(false)
const streak = ref(0)
// 状态接口在未签到时已将今天计入预期连签天数；这里只显示已完成的天数。
const completedStreak = computed(() => Math.max(0, streak.value - (checkedIn.value ? 0 : 1)))
const nextGold = ref(5)
const nextExp = ref(5)
const weekDays = ref([])
const makeupLoading = ref(false)
// 是否可补签：由后端 getCheckinStatus 返回（今天已签+昨天漏签+前天有记录），
// 前端不自行推断，避免与后端 makeupCheckin 的校验逻辑不一致
const canMakeup = ref(false)

function applyStatus(status) {
  if (!status) return
  checkedIn.value = status.checkedIn ?? checkedIn.value
  streak.value = status.streak ?? streak.value
  nextGold.value = status.nextGoldReward ?? nextGold.value
  nextExp.value = status.nextExpReward ?? nextExp.value
  weekDays.value = status.weekDays ?? weekDays.value
  canMakeup.value = status.canMakeup ?? false
}

onMounted(async () => {
  try {
    applyStatus(await getCheckinStatus())
    // If already checked in today and auto-close is enabled, don't show popup
    if (checkedIn.value && props.autoCloseIfDone) {
      emit('close')
      return
    }
    visible.value = true
  } catch (e) {
    console.log('签到状态获取失败:', e)
    emit('close')
  }
})

async function doCheckin() {
  if (loading.value) return
  loading.value = true
  try {
    const res = await postCheckin()
    if (res) {
      checkedIn.value = true
      weekDays.value = weekDays.value.map(d =>
        d.isToday ? { ...d, done: true } : d
      )
      uni.showToast({ title: `金币 +${res.goldReward} · 经验 +${res.expReward}`, icon: 'none' })
      // 奖励已发放；状态刷新失败不应误报为签到失败。
      getCheckinStatus().then(applyStatus).catch(() => {})
    }
  } catch (e) {
    uni.showToast({ title: e.message || '签到失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

async function doMakeup() {
  if (makeupLoading.value) return
  makeupLoading.value = true
  try {
    uni.showModal({
      title: '补签确认',
      content: '将消耗 20 金币补签昨日，恢复连签（补签不发签到奖励）。',
      success: async ({ confirm }) => {
        if (!confirm) { makeupLoading.value = false; return }
        try {
          await makeupCheckin()
          uni.showToast({ title: '补签成功，连签已恢复', icon: 'success' })
          canMakeup.value = false
          // 补签已提交；拉取失败时不重新开放扣费入口。
          await getCheckinStatus().then(applyStatus).catch(() => {})
        } catch (e) {
          uni.showToast({ title: e.message || '补签失败', icon: 'none' })
        } finally {
          makeupLoading.value = false
        }
      },
      fail: () => { makeupLoading.value = false }
    })
  } catch (e) {
    makeupLoading.value = false
  }
}

function close() {
  visible.value = false
  emit('close')
}
</script>

<style lang="scss" scoped>
.checkin-mask {
  position: fixed;
  inset: 0;
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 12px;
  box-sizing: border-box;
  background: rgba(25, 43, 64, 0.53);
}

.checkin-popup {
  width: 100%;
  max-width: 574px;
  max-height: calc(100vh - 24px);
  max-height: calc(100dvh - 24px);
  overflow: auto;
  overscroll-behavior: contain;
  border-radius: 26px;
  background: #fffdfa;
  color: #243746;
  box-shadow: 0 22px 72px rgba(13, 33, 53, 0.28);
}

.checkin-hero {
  position: relative;
  min-height: 176px;
  display: flex;
  align-items: center;
  background: #e6f5f4;
  isolation: isolate;
}

.hero-art,
.hero-wash {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
}

.hero-art {
  left: auto;
  width: 70%;
}

.hero-wash {
  background: linear-gradient(90deg, #ebf7f4 0%, #ebf7f4 21%, rgba(235, 247, 244, 0.88) 42%, rgba(235, 247, 244, 0) 71%);
}

.hero-copy {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  padding: 20px 28px;
}

.hero-tag {
  padding: 5px 10px;
  border-radius: 999px;
  color: #245f59;
  background: rgba(255, 255, 255, 0.85);
  font-size: 12px;
  line-height: 1.2;
  font-weight: 700;
}

.checkin-title {
  margin: 9px 0 4px;
  color: #193643;
  font-size: 32px;
  line-height: 1.2;
  font-weight: 800;
}

.hero-description {
  color: #385c65;
  font-size: 13px;
  line-height: 1.5;
}

.checkin-close,
.checkin-action,
.makeup-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0;
  padding: 0;
  font-family: inherit;
  cursor: pointer;

  &::after {
    border: 0;
  }

  &:focus-visible {
    outline: 2px solid #185b66;
    outline-offset: 2px;
  }
}

.checkin-close {
  position: absolute;
  top: 8px;
  right: 8px;
  display: flex;
  width: 44px;
  height: 44px;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.91);
  color: #294855;
  font-size: 25px;
  line-height: 1;
}

.checkin-body {
  padding: 22px 24px 24px;
}

.progress-heading,
.reward-caption {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.progress-copy,
.checked-copy {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.progress-title,
.checked-title {
  font-size: 16px;
  font-weight: 800;
  line-height: 1.25;
}

.progress-hint,
.checked-caption {
  color: #546772;
  font-size: 12px;
  line-height: 1.4;
}

.streak-chip {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 7px 10px;
  border-radius: 999px;
  background: #fff0d9;
  color: #764312;
  font-size: 12px;
  line-height: 1.2;
  white-space: nowrap;
}

.streak-num {
  font-size: 14px;
  font-weight: 800;
}

.checkin-grid {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 7px;
  margin: 14px 0 16px;
}

.checkin-day {
  box-sizing: border-box;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 9px 2px;
  border: 1px solid #e2e9ec;
  border-radius: 13px;
  background: #f4f7f8;
  color: #3d535f;
  text-align: center;
  line-height: 1.15;

  &.day-final {
    background: #fff5df;
    border-color: #f2d6a5;
  }

  &.day-done {
    background: #e9f7ef;
    border-color: #b9e2ce;
    color: #235944;
  }

  &.day-today:not(.day-done) {
    background: #fff1d8;
    border-color: #d99135;
    box-shadow: inset 0 0 0 1px #d99135;
    color: #78400b;
  }
}

.day-label,
.day-status {
  font-size: 11px;
  white-space: nowrap;
}

.day-label {
  font-weight: 700;
}

.day-icon {
  display: flex;
  width: 26px;
  height: 26px;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: #fbe8ba;
  color: #82470f;
  font-size: 15px;
  font-weight: 800;
}

.day-done .day-icon {
  background: #c9ebd9;
  color: #225e45;
}

.day-today:not(.day-done) .day-status {
  font-weight: 800;
}

.day-reward {
  font-variant-numeric: tabular-nums;
  font-size: 15px;
  font-weight: 800;
}

.claim-area {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.reward-caption {
  padding: 9px 11px;
  border-radius: 12px;
  background: #f1f5f6;
  font-size: 13px;
  font-weight: 700;
}

.reward-values {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.reward-gold,
.reward-exp {
  padding: 4px 8px;
  border-radius: 8px;
  background: #fcebc9;
  color: #754112;
  white-space: nowrap;
}

.reward-exp {
  background: #e5efff;
  color: #2b507c;
}

.checkin-action {
  width: 100%;
  min-height: 48px;
  border-radius: 14px;
  color: #43260b;
  background: linear-gradient(105deg, #ffd27b, #ffac62);
  font-size: 16px;
  line-height: 1.35;
  font-weight: 800;
  box-shadow: 0 4px 10px rgba(167, 87, 22, 0.16);
}

.checkin-action[disabled] {
  opacity: 0.64;
}

.checked-tip {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 13px;
  background: #eaf7ef;
  color: #225944;
}

.checked-icon {
  display: flex;
  flex: 0 0 32px;
  width: 32px;
  height: 32px;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: #c9ebd9;
  font-weight: 800;
}

.makeup-btn {
  min-height: 44px;
  padding: 7px 12px;
  border: 1px solid #b9d5d3;
  border-radius: 12px;
  background: #f7fcfb;
  color: #245f59;
  font-size: 13px;
  line-height: 1.3;
  font-weight: 700;
}

@media (max-width: 479px) {
  .checkin-popup { border-radius: 20px; }
  .checkin-hero { min-height: 135px; }
  .hero-art { width: 84%; }
  .hero-copy { padding: 16px; }
  .checkin-title { font-size: 26px; }
  .checkin-body { padding: 14px 13px 16px; }
  .checkin-grid {
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 6px;
    margin: 10px 0 12px;
  }
  .checkin-day { padding: 6px 2px; gap: 3px; }
  .day-final { grid-column: span 2; }
}

@media (prefers-reduced-motion: reduce) {
  .checkin-popup { animation: none; }
}
</style>
