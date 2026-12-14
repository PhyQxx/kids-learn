<template>
  <AdminListPage class="admin-media-page">
    <template #heading>
      <AdminPageHeader title="宠物管理" description="管理宠物种类和成长形态。" :count="total">
        <template #primary><el-button type="primary" @click="openDialog()">新增宠物</el-button></template>
      </AdminPageHeader>
    </template>
    <div ref="tableBox">
    <el-table empty-text="暂无宠物，可新增第一种" :data="tableData" stripe v-loading="loading" :max-height="tableMaxHeight">
      <el-table-column label="形象" width="80">
        <template #default="{ row }">
          <button type="button" class="thumb-cell" :disabled="!isImageUrl(row.baseImageUrl)" aria-label="预览图片" @click="previewImage(row.baseImageUrl)">
            <img v-if="isImageUrl(row.baseImageUrl)" :src="row.baseImageUrl" class="thumb-img" alt="" loading="lazy" />
            <span v-else class="thumb-emoji">{{ row.baseImageUrl || '-' }}</span>
          </button>
        </template>
      </el-table-column>
      <el-table-column prop="petCode" label="宠物代码" />
      <el-table-column prop="petName" label="宠物名称" />
      <el-table-column prop="petType" label="类型" width="80">
        <template #default="{ row }">{{ ['', '动物', '植物', '幻想'][row.petType] }}</template>
      </el-table-column>
      <el-table-column prop="unlockCost" label="解锁价格" width="100" />
      <el-table-column prop="isDefault" label="默认宠物" width="100">
        <template #default="{ row }"><el-tag :type="row.isDefault ? 'success' : 'info'" size="small">{{ row.isDefault ? '是' : '否' }}</el-tag></template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="80">
        <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作" width="240">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
          <el-button link type="primary" @click="openEvolution(row)">进化配置</el-button>
          <el-button link type="danger" @click="handleDelete(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-if="total > 0" :total="total" :page-size="pageSize"
      v-model:current-page="currentPage" layout="total, prev, pager, next" @current-change="fetchData" />
    </div>

    <!-- 宠物编辑 -->
    <template #overlays>
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑宠物' : '新增宠物'" width="500">
      <el-form :model="form" label-width="80px">
        <el-form-item label="宠物代码"><el-input v-model="form.petCode" /></el-form-item>
        <el-form-item label="宠物名称"><el-input v-model="form.petName" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.petType"><el-option label="动物" :value="1" /><el-option label="植物" :value="2" /><el-option label="幻想" :value="3" /></el-select>
        </el-form-item>
        <el-form-item label="形象">
          <ImageInput v-model="form.baseImageUrl" hint="宠物基础形象" />
        </el-form-item>
        <el-form-item label="进化等级"><el-input v-model="form.evolveLevels" placeholder="如 3,5,7,9" /></el-form-item>
        <el-form-item label="解锁价格"><el-input-number v-model="form.unlockCost" :min="0" /></el-form-item>
        <el-form-item label="默认宠物"><el-switch v-model="form.isDefault" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="状态"><el-switch v-model="form.status" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave" :loading="saving">保存</el-button>
      </template>
    </el-dialog>

    <!-- 进化配置 -->
    <el-dialog v-model="evoDialogVisible" title="进化配置" width="600">
      <el-table :data="evolutions" stripe>
        <el-table-column prop="evolveLevel" label="进化等级" width="100" />
        <el-table-column label="进化形象" width="90">
          <template #default="{ row }">
            <div class="thumb-cell" @click="previewImage(row.imageUrl)">
              <img v-if="isImageUrl(row.imageUrl)" :src="row.imageUrl" class="thumb-img" />
              <span v-else class="thumb-emoji">{{ row.imageUrl || '-' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" />
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEvoDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDeleteEvo(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-button style="margin-top:12px" @click="openEvoDialog()">+ 添加进化阶段</el-button>
      <el-dialog v-model="evoFormVisible" :title="evoEditingId ? '编辑进化' : '新增进化'" width="400" append-to-body>
        <el-form :model="evoForm" label-width="90px">
          <el-form-item label="进化等级"><el-input-number v-model="evoForm.evolveLevel" :min="1" :max="10" /></el-form-item>
          <el-form-item label="进化形象">
            <ImageInput v-model="evoForm.imageUrl" hint="宠物进化后形象" />
          </el-form-item>
          <el-form-item label="特效图">
            <ImageInput v-model="evoForm.effectUrl" hint="宠物进化特效图" />
          </el-form-item>
          <el-form-item label="描述"><el-input v-model="evoForm.description" /></el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="evoFormVisible = false">取消</el-button>
          <el-button type="primary" @click="saveEvolution">保存</el-button>
        </template>
      </el-dialog>
    </el-dialog>

    </template>
  </AdminListPage>
</template>

<script setup lang="ts">
import AdminListPage from '@/components/admin/AdminListPage.vue'
import AdminPageHeader from '@/components/admin/AdminPageHeader.vue'
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getPetList, savePet, deletePet, getPetEvolutions, savePetEvolution, deletePetEvolution } from '@/api/request'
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

const loading = ref(false)
const saving = ref(false)
const tableData = ref<any[]>([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(20)
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const evoDialogVisible = ref(false)
const evoFormVisible = ref(false)
const evoEditingId = ref<number | null>(null)
const currentPetId = ref<number>(0)
const evolutions = ref<any[]>([])

const form = reactive({
  petCode: '', petName: '', petType: 1, baseImageUrl: '', evolveLevels: '3,5,7,9',
  unlockCost: 0, isDefault: 0, status: 1
})
const evoForm = reactive({ evolveLevel: 3, imageUrl: '', effectUrl: '', description: '' })

async function fetchData() {
  loading.value = true
  try {
    const res = await getPetList({ page: currentPage.value, pageSize: pageSize.value })
    if (res.code === 200) { tableData.value = res.data.list; total.value = res.data.total }
  } finally { loading.value = false }
}

function openDialog(row?: any) {
  if (row) { editingId.value = row.id; Object.assign(form, row) }
  else { editingId.value = null; Object.assign(form, { petCode: '', petName: '', petType: 1, baseImageUrl: '', evolveLevels: '3,5,7,9', unlockCost: 0, isDefault: 0, status: 1 }) }
  dialogVisible.value = true
}

async function handleSave() {
  saving.value = true
  try {
    const res = await savePet({ ...form, id: editingId.value })
    if (res.code === 200) { ElMessage.success('保存成功'); dialogVisible.value = false; fetchData() }
    else ElMessage.error(res.msg)
  } finally { saving.value = false }
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('确认删除？', '提示', { type: 'warning' })
  const res = await deletePet(id)
  if (res.code === 200) { ElMessage.success('删除成功'); fetchData() }
}

async function openEvolution(row: any) {
  currentPetId.value = row.id
  const res = await getPetEvolutions(row.id)
  if (res.code === 200) evolutions.value = res.data
  evoDialogVisible.value = true
}

function openEvoDialog(row?: any) {
  if (row) { evoEditingId.value = row.id; Object.assign(evoForm, row) }
  else { evoEditingId.value = null; Object.assign(evoForm, { evolveLevel: 3, imageUrl: '', effectUrl: '', description: '' }) }
  evoFormVisible.value = true
}

async function saveEvolution() {
  const res = await savePetEvolution({ ...evoForm, id: evoEditingId.value, petId: currentPetId.value })
  if (res.code === 200) { ElMessage.success('保存成功'); evoFormVisible.value = false; openEvolution({ id: currentPetId.value }) }
}

async function handleDeleteEvo(id: number) {
  await ElMessageBox.confirm('确认删除此进化阶段？', '提示', { type: 'warning' })
  const res = await deletePetEvolution(id)
  if (res.code === 200) {
    ElMessage.success('删除成功')
    openEvolution({ id: currentPetId.value })
  }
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
