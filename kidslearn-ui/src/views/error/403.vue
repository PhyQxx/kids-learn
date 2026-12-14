<template>
  <main class="error-page">
    <div class="error-content">
      <div class="error-emoji">🔒</div>
      <h1 class="error-code">403</h1>
      <p class="error-message">权限不足</p>
      <p class="error-desc">抱歉，您没有权限访问此页面</p>
      <el-button type="primary" @click="goHome">
        返回首页
      </el-button>
    </div>
  </main>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()

function goHome() {
  router.push('/dashboard')
}
</script>

<style scoped>
.error-page {
  min-height: 100vh;
  min-height: 100dvh;
  padding:16px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--admin-bg);
}

.error-content {
  text-align: center;
  width:min(100%,420px);
  padding:clamp(21px,7vw,40px);
  border:1px solid var(--admin-border);
  border-radius:22px;
  background:var(--admin-surface);
  box-shadow:var(--shadow-popover);
}

.error-emoji {
  font-size:42px;
  margin-bottom: 20px;
  animation: shake 0.5s ease-in-out;
}

@keyframes shake {
  0%, 100% { transform: translateX(0); }
  25% { transform: translateX(-5px); }
  75% { transform: translateX(5px); }
}

.error-code {
  font-size: 72px;
  font-weight: 800;
  color: var(--color-warning-700);
  margin: 0;
  line-height: 1;
}

.error-message {
  font-size: 24px;
  font-weight: 600;
  color: var(--admin-text);
  margin: 16px 0 8px;
}

.error-desc {
  font-size: 14px;
  color: var(--admin-muted);
  margin-bottom: 32px;
}
</style>
