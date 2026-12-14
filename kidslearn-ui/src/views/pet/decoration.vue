<template>
  <AdminListPage class="admin-media-page">
    <template #heading>
      <AdminPageHeader title="装饰管理" description="维护宠物可搭配的装饰资源。" :count="total">
        <template #primary><el-button type="primary" @click="openDialog()">新增装饰</el-button></template>
      </AdminPageHeader>
    </template>
    <div ref="tableBox">
    <el-table empty-text="暂无装饰，可新增第一件" :data="tableData" stripe v-loading="loading" :max-height="tableMaxHeight">
      <el-table-column label="形象" width="80">
        <template #default="{ row }">
          <button type="button" class="thumb-cell" :disabled="!isImageUrl(row.imageUrl)" aria-label="预览图片" @click="previewImage(row.imageUrl)">
            <img v-if="isImageUrl(row.imageUrl)" :src="row.imageUrl" class="thumb-img" alt="" loading="lazy" />
            <span v-else class="thumb-emoji">{{ row.imageUrl || '-' }}</span>
          </button>
        </template>
      </el-table-column>
      <el-table-column prop="decoCode" label="装饰代码" />
      <el-table-column prop="decoName" label="装饰名称" />
      <el-table-column prop="slot" label="部位" width="100">
        <template #default="{ row }">{{ slotMap[row.slot] || row.slot }}</template>
      </el-table-column>
      <el-table-column prop="priceGold" label="金币价" width="80" />
      <el-table-column prop="priceDiamond" label="钻石价" width="80" />
      <el-table-column prop="rarity" label="稀有度" width="80">
        <template #default="{ row }">{{ ['', '普通', '稀有', '传说'][row.rarity] }}</template>
      </el-table-column>
      <el-table-column prop="isLimited" label="限定" width="80">
        <template #default="{ row }"><el-tag :type="row.isLimited ? 'warning' : 'info'" size="small">{{ row.isLimited ? '是' : '否' }}</el-tag></template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="80">
        <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
          <el-button link type="danger" @click="handleDelete(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-if="total > 0" :total="total" :page-size="pageSize"
      v-model:current-page="currentPage" layout="total, prev, pager, next" @current-change="fetchData" />
    </div>
    <template #overlays>
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑装饰' : '新增装饰'" width="500">
      <el-form :model="form" label-width="80px">
        <el-form-item label="装饰代码"><el-input v-model="form.decoCode" /></el-form-item>
        <el-form-item label="装饰名称"><el-input v-model="form.decoName" /></el-form-item>
        <el-form-item label="部位">
          <el-select v-model="form.slot">
            <el-option v-for="(v, k) in slotMap" :key="k" :label="v" :value="k" />
          </el-select>
        </el-form-item>
        <el-form-item label="形象">
          <ImageInput v-model="form.imageUrl" hint="宠物装饰形象" />
        </el-form-item>
        <el-form-item label="层级"><el-input-number v-model="form.layerOrder" :min="0" /></el-form-item>
        <el-form-item label="金币价"><el-input-number v-model="form.priceGold" :min="0" /></el-form-item>
        <el-form-item label="钻石价"><el-input-number v-model="form.priceDiamond" :min="0" /></el-form-item>
        <el-form-item label="稀有度"><el-select v-model="form.rarity"><el-option label="普通" :value="1" /><el-option label="稀有" :value="2" /><el-option label="传说" :value="3" /></el-select></el-form-item>
        <el-form-item label="限定"><el-switch v-model="form.isLimited" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="状态"><el-switch v-model="form.status" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave" :loading="saving">保存</el-button>
      </template>
    </el-dialog>

    </template>
  </AdminListPage>
</template>

<script setup lang="ts">
import AdminListPage from '@/components/admin/AdminListPage.vue'
import AdminPageHeader from '@/components/admin/AdminPageHeader.vue'
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getDecorationList, saveDecoration, deleteDecoration } from '@/api/request'
import { useTableHeight } from '@/composables/useTableHeight'
import ImageInput from '@/components/ImageInput.vue'

const { tableBox, tableMaxHeight } = useTableHeight()

const URL_RE = /^(https?:|data:|\/\/|\/static\/)/
function isImageUrl(value?: string) {
  return !!value && URL_RE.test(value)
}
function previewImage(src?: string) {
  if (!isImageUrl(src)) return
  const overlay = document.createElement('div')
  overlay.style.cssText = 'position:fixed;top:0;left:0;width:100%;height:100%;background:rgba(0,0,0,0.7);display:flex;align-items:center;justify-content:center;z-index:9999;cursor:pointer'
  overlay.onclick = () => document.body.removeChild(overlay)
  const img = document.createElement('img')
  img.src = src!
  img.style.cssText = 'max-width:90%;max-height:90%;object-fit:contain;border-radius:8px'
  img.onerror = () => document.body.removeChild(overlay)
  overlay.appendChild(img)
  document.body.appendChild(overlay)
}

const slotMap: Record<string, string> = { HEAD: '头部', BODY: '身体', FACE: '脸部', BACK: '背部', FOOT: '脚部', EFFECT: '特效' }
const loading = ref(false)
const saving = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(20)
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)

const form = reactive({
  decoCode: '', decoName: '', slot: 'HEAD', imageUrl: '', layerOrder: 0,
  priceGold: 0, priceDiamond: 0, rarity: 1, isLimited: 0, status: 1
})

async function fetchData() {
  loading.value = true
  try {
    const res = await getDecorationList({ page: currentPage.value, pageSize: pageSize.value })
    if (res.code === 200) { tableData.value = res.data.list; total.value = res.data.total }
  } finally { loading.value = false }
}

function openDialog(row?: any) {
  if (row) { editingId.value = row.id; Object.assign(form, row) }
  else { editingId.value = null; Object.assign(form, { decoCode: '', decoName: '', slot: 'HEAD', imageUrl: '', layerOrder: 0, priceGold: 0, priceDiamond: 0, rarity: 1, isLimited: 0, status: 1 }) }
  dialogVisible.value = true
}

async function handleSave() {
  saving.value = true
  try {
    const res = await saveDecoration({ ...form, id: editingId.value })
    if (res.code === 200) { ElMessage.success('保存成功'); dialogVisible.value = false; fetchData() }
    else ElMessage.error(res.msg)
  } finally { saving.value = false }
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('确认删除？', '提示', { type: 'warning' })
  const res = await deleteDecoration(id)
  if (res.code === 200) { ElMessage.success('删除成功'); fetchData() }
}

onMounted(() => fetchData())
</script>

<style scoped>
.thumb-cell {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 50px;
  height: 50px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #f7f8fa;
  cursor: pointer;
  overflow: hidden;
}

.thumb-cell:hover {
  transform: scale(1.05);
  transition: transform 0.2s;
}

.thumb-img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.thumb-emoji {
  font-size: 28px;
  line-height: 1;
  color: #c0c4cc;
}
</style>
