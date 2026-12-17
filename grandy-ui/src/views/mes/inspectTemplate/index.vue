<template>
  <div>
    <PageHeading title="检验方案" />
    <el-card>
      <el-form :model="query" :inline="true">
        <el-form-item label="方案编码">
          <el-input v-model="query.templateCode" clearable />
        </el-form-item>
        <el-form-item label="检验类型">
          <el-select v-model="query.inspectType" clearable style="width: 120px">
            <el-option label="IQC" value="IQC" />
            <el-option label="IPQC" value="IPQC" />
            <el-option label="FQC" value="FQC" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">搜索</el-button>
          <el-button type="primary" plain @click="openDialog()">新增方案</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="templateCode" label="方案编码" width="170" />
        <el-table-column prop="templateName" label="方案名称" min-width="180" />
        <el-table-column label="适用物料" min-width="150">
          <template #default="{ row }">{{ row.materialName || '通用' }}</template>
        </el-table-column>
        <el-table-column prop="inspectType" label="类型" width="90" />
        <el-table-column prop="version" label="版本" width="80" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row.id)">编辑</el-button>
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑检验方案' : '新增检验方案'" width="860px">
      <el-form :model="form" label-width="90px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="方案编码" required><el-input v-model="form.templateCode" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="方案名称" required><el-input v-model="form.templateName" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="适用物料">
              <el-select v-model="form.materialId" clearable filterable placeholder="留空表示通用" style="width: 100%">
                <el-option v-for="m in materials" :key="m.id" :label="`${m.materialCode} ${m.materialName}`" :value="m.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="检验类型">
              <el-select v-model="form.inspectType" style="width: 100%">
                <el-option label="IQC" value="IQC" />
                <el-option label="IPQC" value="IPQC" />
                <el-option label="FQC" value="FQC" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="版本"><el-input v-model="form.version" /></el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="检验项目">
          <div style="width: 100%">
            <el-button size="small" type="primary" plain style="margin-bottom: 8px" @click="addItem">添加检验项</el-button>
            <el-table :data="form.items" size="small" border>
              <el-table-column label="序" width="60">
                <template #default="{ row }"><el-input-number v-model="row.itemOrder" :min="1" :controls="false" size="small" style="width: 100%" /></template>
              </el-table-column>
              <el-table-column label="检验项名称" min-width="140">
                <template #default="{ row }"><el-input v-model="row.itemName" size="small" /></template>
              </el-table-column>
              <el-table-column label="检验方法/量具" width="130">
                <template #default="{ row }"><el-input v-model="row.inspectMethod" size="small" /></template>
              </el-table-column>
              <el-table-column label="标准值" width="110">
                <template #default="{ row }"><el-input v-model="row.standardValue" size="small" /></template>
              </el-table-column>
              <el-table-column label="下限" width="90">
                <template #default="{ row }"><el-input-number v-model="row.lowerLimit" :controls="false" :precision="4" size="small" style="width: 100%" /></template>
              </el-table-column>
              <el-table-column label="上限" width="90">
                <template #default="{ row }"><el-input-number v-model="row.upperLimit" :controls="false" :precision="4" size="small" style="width: 100%" /></template>
              </el-table-column>
              <el-table-column label="单位" width="70">
                <template #default="{ row }"><el-input v-model="row.unit" size="small" /></template>
              </el-table-column>
              <el-table-column width="50">
                <template #default="{ $index }"><el-button link type="danger" @click="form.items.splice($index, 1)">删</el-button></template>
              </el-table-column>
            </el-table>
          </div>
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
  getInspectTemplatePage,
  getInspectTemplateDetail,
  addInspectTemplate,
  updateInspectTemplate,
  deleteInspectTemplate,
  getMaterialList
} from '@/api/mes'
import type { MesInspectTemplate, MesInspectTemplateItem, MesMaterial } from '@/types/mes'

const loading = ref(false)
const rows = ref<MesInspectTemplate[]>([])
const total = ref(0)
const materials = ref<MesMaterial[]>([])
const dialogVisible = ref(false)

const query = reactive({ templateCode: '', inspectType: '', pageNum: 1, pageSize: 10 })
const form = reactive<{
  id?: number
  templateCode: string
  templateName: string
  materialId?: number
  inspectType: string
  version: string
  status: number
  remark: string
  items: MesInspectTemplateItem[]
}>({
  templateCode: '',
  templateName: '',
  materialId: undefined,
  inspectType: 'IPQC',
  version: 'V1',
  status: 1,
  remark: '',
  items: []
})

async function loadData() {
  loading.value = true
  try {
    const res = await getInspectTemplatePage(query)
    rows.value = res.data.rows
    total.value = res.data.totalRowCount
  } finally {
    loading.value = false
  }
}

async function openDialog(id?: number) {
  if (id) {
    const res = await getInspectTemplateDetail(id)
    Object.assign(form, {
      ...res.data,
      items: (res.data.items || []).map((i) => ({ ...i }))
    })
  } else {
    Object.assign(form, {
      id: undefined,
      templateCode: '',
      templateName: '',
      materialId: undefined,
      inspectType: 'IPQC',
      version: 'V1',
      status: 1,
      remark: '',
      items: []
    })
  }
  dialogVisible.value = true
}

function addItem() {
  form.items.push({
    itemOrder: form.items.length + 1,
    itemName: '',
    inspectMethod: '',
    standardValue: '',
    lowerLimit: null,
    upperLimit: null,
    unit: ''
  })
}

async function submitForm() {
  if (form.id) await updateInspectTemplate(form)
  else await addInspectTemplate(form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadData()
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('确认删除该检验方案？', '提示', { type: 'warning' })
  await deleteInspectTemplate([id])
  loadData()
}

onMounted(async () => {
  const mRes = await getMaterialList()
  materials.value = mRes.data || []
  loadData()
})
</script>
