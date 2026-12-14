<template>
  <main class="sso-callback"><div class="sso-status" role="status" aria-live="polite">
    <el-icon class="is-loading" :size="28"><Loading /></el-icon>
    <p>{{ status }}</p>
  </div></main>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const status = ref('正在完成登录...')

onMounted(() => {
  try {
    // 后端 SSO 登录成功后重定向到 /sso/callback#access_token=...&refresh_token=...&expires_in=...&user=...
    const params = new URLSearchParams(window.location.hash.substring(1))
    const accessToken = params.get('access_token')
    const refreshToken = params.get('refresh_token')
    const userRaw = params.get('user')

    if (!accessToken || !refreshToken || !userRaw) {
      throw new Error('登录凭据缺失')
    }

    const userInfo = JSON.parse(userRaw)
    const expiresIn = Number(params.get('expires_in') || 7200)
    userStore.setTokens(accessToken, refreshToken, Date.now() + expiresIn * 1000)
    userStore.setUserInfo(userInfo)
    ElMessage.success('登录成功')
    router.replace('/dashboard')
  } catch {
    status.value = '登录失败，正在返回登录页...'
    setTimeout(() => router.replace({ path: '/login', query: { sso_error: 'SSO 回调数据无效' } }), 800)
  }
})
</script>

<style scoped>
.sso-callback {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  min-height: 100vh;
  min-height: 100dvh;
  padding: 16px;
  color: var(--admin-muted);
  background: var(--admin-bg);
}
.sso-status { display:grid;place-items:center;gap:12px;max-width:100%;padding:24px;border:1px solid var(--admin-border);border-radius:20px;background:var(--admin-surface);box-shadow:var(--admin-shadow);text-align:center; }
</style>
