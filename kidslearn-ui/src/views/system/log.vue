<template>
  <AdminListPage>
    <template #heading>
      <AdminPageHeader title="操作日志" description="按模块定位管理员的操作记录。" :count="total" />
    </template>
    <template #filters>
      <AdminFilterBar :loading="loading" :collapsible="false" @search="applyFilters" @reset="resetFilters">
      <el-select v-model="filterModule" placeholder="筛选模块" clearable>
        <el-option label="学科" value="subject" /><el-option label="课程" value="course" /><el-option label="题目" value="question" />
        <el-option label="宠物" value="pet" /><el-option label="成就" value="achievement" /><el-option label="用户" value="user" />
      </el-select>
      </AdminFilterBar>
    </template>
    <div ref="tableBox">

    <el-table empty-text="当前筛选条件下暂无操作记录" :data="tableData" stripe v-loading="loading" :max-height="tableMaxHeight">
      <el-table-column prop="adminUserId" label="操作人" width="100" />
      <el-table-column prop="module" label="模块" width="100" />
      <el-table-column prop="action" label="操作" width="100" />
      <el-table-column prop="targetType" label="对象类型" width="100" />
      <el-table-column prop="targetId" label="对象ID" width="80" />
      <el-table-column prop="ip" label="IP" width="130" />
      <el-table-column prop="createTime" label="操作时间" width="180" />
    </el-table>
    <el-pagination v-if="total > 0" :total="total" :page-size="pageSize"
      v-model:current-page="currentPage" layout="total, prev, pager, next" @current-change="fetchData" />
    </div>

  </AdminListPage>
</template>

<script setup lang="ts">
import AdminListPage from '@/components/admin/AdminListPage.vue'
import AdminPageHeader from '@/components/admin/AdminPageHeader.vue'
import AdminFilterBar from '@/components/admin/AdminFilterBar.vue'
import { ref, onMounted } from 'vue'
import { getLogList } from '@/api/request'
import { useTableHeight } from '@/composables/useTableHeight'

const { tableBox, tableMaxHeight } = useTableHeight()

const loading = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(20)
const filterModule = ref('')

function resetFilters() {
  filterModule.value = ''; applyFilters()
}

function applyFilters() {
  currentPage.value = 1
  void fetchData()
}

async function fetchData() {
  loading.value = true
  try {
    const res = await getLogList({ page: currentPage.value, pageSize: pageSize.value, module: filterModule.value || undefined })
    if (res.code === 200) { tableData.value = res.data.list; total.value = res.data.total }
  } finally { loading.value = false }
}

onMounted(() => fetchData())
</script>
