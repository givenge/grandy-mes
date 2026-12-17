<template>
  <div>
    <PageHeading title="物料管理" />
    <el-card>
      <el-form :model="query" :inline="true">
        <el-form-item label="编码">
          <el-input v-model="query.materialCode" clearable />
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model="query.materialName" clearable />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="query.materialType" clearable style="width: 120px">
            <el-option label="原料" value="RAW" />
            <el-option label="半成品" value="SEMI" />
            <el-option label="成品" value="FINISHED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">搜索</el-button>
          <el-button @click="resetQuery">重置</el-button>
          <el-button type="primary" plain @click="openDialog()">新增物料</el-button>
          <el-button @click="handleDownloadTemplate">下载模板</el-button>
          <el-button type="success" plain :loading="importing" @click="triggerImport">批量导入</el-button>
          <el-button @click="handleExport">导出 Excel</el-button>
          <input ref="fileInputRef" type="file" accept=".xlsx,.xls" style="display: none" @change="handleFileChange" />
        </el-form-item>
      </el-form>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="materialCode" label="物料编码" width="150" />
        <el-table-column prop="materialName" label="物料名称" min-width="160" />
        <el-table-column prop="spec" label="规格型号" min-width="140" />
        <el-table-column prop="materialType" label="类型" width="100">
          <template #default="{ row }">
            <el-tag>{{ typeMap[row.materialType] || row.materialType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="unit" label="单位" width="80" />
        <el-table-column prop="safetyStock" label="安全库存" width="110" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        layout="total, sizes, prev, pager, next"
        style="margin-top: 16px; justify-content: flex-end"
        @size-change="loadData"
        @current-change="loadData"
      />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑物料' : '新增物料'" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="物料编码" required>
          <el-input v-model="form.materialCode" />
        </el-form-item>
        <el-form-item label="物料名称" required>
          <el-input v-model="form.materialName" />
        </el-form-item>
        <el-form-item label="规格型号">
          <el-input v-model="form.spec" />
        </el-form-item>
        <el-form-item label="物料类型">
          <el-select v-model="form.materialType" style="width: 100%">
            <el-option label="原料" value="RAW" />
            <el-option label="半成品" value="SEMI" />
            <el-option label="成品" value="FINISHED" />
          </el-select>
        </el-form-item>
        <el-form-item label="计量单位">
          <el-input v-model="form.unit" />
        </el-form-item>
        <el-form-item label="安全库存">
          <el-input-number v-model="form.safetyStock" :min="0" :precision="2" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeading from '@/components/PageHeading.vue'
import {
  getMaterialPage,
  addMaterial,
  updateMaterial,
  deleteMaterial,
  downloadMaterialTemplate,
  exportMaterialsExcel,
  importMaterialsExcel
} from '@/api/mes'
import type { MesMaterial } from '@/types/mes'

const typeMap: Record<string, string> = { RAW: '原料', SEMI: '半成品', FINISHED: '成品' }
const loading = ref(false)
const rows = ref<MesMaterial[]>([])
const total = ref(0)
const dialogVisible = ref(false)
const importing = ref(false)
const fileInputRef = ref<HTMLInputElement | null>(null)

async function handleDownloadTemplate() {
  await downloadMaterialTemplate()
}

async function handleExport() {
  await exportMaterialsExcel({
    materialCode: query.materialCode,
    materialName: query.materialName,
    materialType: query.materialType
  })
}

function triggerImport() {
  fileInputRef.value?.click()
}

async function handleFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  importing.value = true
  try {
    const res = await importMaterialsExcel(file)
    const d = res.data
    ElMessage.success(`导入完成：新增 ${d.inserted} 条，更新 ${d.updated} 条，跳过 ${d.skipped} 条`)
    loadData()
  } finally {
    importing.value = false
    input.value = ''
  }
}

const query = reactive({ materialCode: '', materialName: '', materialType: '', pageNum: 1, pageSize: 10 })
const form = reactive<Record<string, unknown>>({
  id: undefined, materialCode: '', materialName: '', spec: '', materialType: 'RAW', unit: 'PCS', safetyStock: 0, status: 1, remark: ''
})

async function loadData() {
  loading.value = true
  try {
    const res = await getMaterialPage(query)
    rows.value = res.data.rows
    total.value = res.data.totalRowCount
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  query.materialCode = ''
  query.materialName = ''
  query.materialType = ''
  query.pageNum = 1
  loadData()
}

function openDialog(row?: MesMaterial) {
  Object.assign(form, row || {
    id: undefined, materialCode: '', materialName: '', spec: '', materialType: 'RAW', unit: 'PCS', safetyStock: 0, status: 1, remark: ''
  })
  dialogVisible.value = true
}

async function submitForm() {
  if (form.id) {
    await updateMaterial(form)
  } else {
    await addMaterial(form)
  }
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadData()
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('确认删除该物料？', '提示', { type: 'warning' })
  await deleteMaterial([id])
  ElMessage.success('删除成功')
  loadData()
}

onMounted(loadData)
</script>
