<template>
  <AdminListPage class="content-explorer" compact-results>
    <template #heading>
      <AdminPageHeader title="闯关管理" :description="description">
        <template #primary>
          <el-button type="primary" @click="activePanel?.openCreate()">
            <el-icon><Plus /></el-icon>{{ createLabel }}
          </el-button>
        </template>
      </AdminPageHeader>
    </template>

    <template #filters>
      <div class="content-toolbar">
        <nav v-if="view !== 'levels'" class="view-switch" aria-label="闯关管理视图">
          <button type="button" :aria-pressed="view === 'subjects'" @click="view = 'subjects'">学科</button>
          <button type="button" :aria-pressed="view === 'grades'" @click="view = 'grades'">年级管理</button>
        </nav>
        <nav v-else class="level-context" aria-label="当前学科">
          <el-button text :icon="ArrowLeft" @click="view = 'subjects'">返回学科列表</el-button>
          <span aria-current="page">{{ subject?.subjectName }} · 关卡</span>
        </nav>

        <el-form v-if="view === 'subjects'" class="subject-search" role="search" aria-label="搜索学科" @submit.prevent="applySearch">
          <el-input v-model="keyword" clearable :prefix-icon="Search" aria-label="学科名称"
            placeholder="搜索学科名称" @clear="clearSearch" />
          <el-button native-type="submit">查询</el-button>
        </el-form>
      </div>
    </template>

    <SubjectPanel v-if="view === 'subjects'" ref="activePanel" :keyword="appliedKeyword" @select="openSubject" />
    <GradePanel v-else-if="view === 'grades'" ref="activePanel" />
    <LevelPanel v-else-if="subject" ref="activePanel" :subject="subject" />
  </AdminListPage>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { ArrowLeft, Plus, Search } from '@element-plus/icons-vue'
import type { AdminRecord } from '@/api/request'
import AdminListPage from '@/components/admin/AdminListPage.vue'
import AdminPageHeader from '@/components/admin/AdminPageHeader.vue'
import SubjectPanel from './panels/SubjectPanel.vue'
import GradePanel from './panels/GradePanel.vue'
import LevelPanel from './panels/LevelPanel.vue'

const view = ref<'subjects' | 'grades' | 'levels'>('subjects')
const subject = ref<AdminRecord | null>(null)
const activePanel = ref<{ openCreate: () => void; reload?: () => void } | null>(null)
const keyword = ref('')
const appliedKeyword = ref('')

const createLabel = computed(() => ({ subjects: '新增学科', grades: '新增年级', levels: '新增关卡' })[view.value])
const description = computed(() => ({
  subjects: '维护学科与展示顺序，点击「管理关卡」进入该学科。',
  grades: '维护年级与适用年龄范围。',
  levels: '查看并配置当前学科的关卡、抽题数量和奖励。',
})[view.value])

function openSubject(row: AdminRecord) {
  subject.value = row
  view.value = 'levels'
}

function applySearch() {
  const value = keyword.value.trim()
  if (value === appliedKeyword.value) activePanel.value?.reload?.()
  else appliedKeyword.value = value
}
function clearSearch() {
  keyword.value = ''
  applySearch()
}
</script>

<style scoped>
.content-toolbar { display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;padding:var(--space-2) var(--admin-list-padding);border:1px solid var(--admin-border);border-radius:var(--radius-card);background:var(--admin-surface); }
.view-switch { display:inline-flex;gap:2px;padding:2px;border-radius:9px;border:1px solid var(--admin-border);background:var(--admin-surface-soft); }
.view-switch button { min-height:31px;border:0;padding:0 11px;border-radius:6px;background:transparent;font-weight:650;color:var(--admin-muted);cursor:pointer;white-space:nowrap; }
.view-switch button[aria-pressed=true] { background:var(--admin-surface);color:var(--kl-accent);box-shadow:0 1px 3px #10192d25; }
.subject-search,.level-context { display:flex;gap:8px;min-width:0;align-items:center; }
.subject-search { width:min(100%,286px); }
.subject-search :deep(.el-input) { min-width:0; }
.subject-search :deep(.el-button) { flex:none;margin:0; }
.level-context { flex-wrap:wrap; }
.level-context span { background:var(--admin-selected);color:var(--kl-accent);border-radius:8px;padding:3px 8px;font-size:12px;overflow-wrap:anywhere; }
@media(max-width:767px) {
  .content-toolbar { align-items:flex-start; }
  .subject-search { width:100%; }
}
</style>
