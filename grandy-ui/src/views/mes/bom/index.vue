<template>
  <div>
    <PageHeading title="BOM 清单" />
    <el-card>
      <el-form :model="query" :inline="true">
        <el-form-item label="BOM编码">
          <el-input v-model="query.bomCode" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">搜索</el-button>
          <el-button type="primary" plain @click="openDialog()">新增 BOM</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="bomCode" label="BOM编码" width="150" />
        <el-table-column prop="materialName" label="产品物料" min-width="160" />
        <el-table-column prop="version" label="版本" width="90" />
        <el-table-column prop="defaultFlag" label="默认" width="80">
          <template #default="{ row }">
            <el-tag :type="row.defaultFlag === 1 ? 'success' : 'info'">{{ row.defaultFlag === 1 ? '是' : '否' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑 BOM' : '新增 BOM'" width="720px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="BOM编码" required>
          <el-input v-model="form.bomCode" />
        </el-form-item>
        <el-form-item label="产品物料" required>
          <el-select v-model="form.materialId" filterable style="width: 100%">
            <el-option v-for="m in materials" :key="m.id" :label="`${m.materialCode} ${m.materialName}`" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="版本">
          <el-input v-model="form.version" style="width: 160px" />
        </el-form-item>
        <el-form-item label="BOM明细">
          <div style="width: 100%">
            <el-button size="small" type="primary" plain @click="addItem" style="margin-bottom: 8px">添加子物料</el-button>
            <el-table :data="form.items" size="small" border>
              <el-table-column label="子物料" min-width="200">
                <template #default="{ row }">
                  <el-select v-model="row.childMaterialId" filterable style="width: 100%">
                    <el-option v-for="m in materials" :key="m.id" :label="`${m.materialCode} ${m.materialName}`" :value="m.id" />
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column label="单耗" width="130">
                <template #default="{ row }">
                  <el-input-number v-model="row.quantity" :min="0.0001" :precision="2" size="small" style="width: 100%" />
                </template>
              </el-table-column>
              <el-table-column label="损耗(%)" width="120">
                <template #default="{ row }">
                  <el-input-number v-model="row.lossRate" :min="0" :precision="2" size="small" style="width: 100%" />
                </template>
              </el-table-column>
              <el-table-column width="70">
                <template #default="{ $index }">
                  <el-button link type="danger" @click="form.items.splice($index, 1)">删除</el-button>
                </template>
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
import { getBomPage, getBomDetail, addBom, updateBom, deleteBom, getMaterialList } from '@/api/mes'
import type { MesBom, MesBomItem, MesMaterial } from '@/types/mes'

const loading = ref(false)
const rows = ref<MesBom[]>([])
const materials = ref<MesMaterial[]>([])
const total = ref(0)
const dialogVisible = ref(false)
const query = reactive({ bomCode: '', pageNum: 1, pageSize: 10 })

const form = reactive<{
  id?: number
  bomCode: string
  materialId?: number
  version: string
  defaultFlag: number
  status: number
  remark: string
  items: MesBomItem[]
}>({
  bomCode: '', version: 'V1', defaultFlag: 1, status: 1, remark: '', items: []
})

async function loadData() {
  loading.value = true
  try {
    const res = await getBomPage(query)
    rows.value = res.data.rows
    total.value = res.data.totalRowCount
  } finally {
    loading.value = false
  }
}

async function openDialog(id?: number) {
  if (id) {
    const res = await getBomDetail(id)
    Object.assign(form, {
      ...res.data,
      items: (res.data.items || []).map((i) => ({ ...i }))
    })
  } else {
    Object.assign(form, { id: undefined, bomCode: '', materialId: undefined, version: 'V1', defaultFlag: 1, status: 1, remark: '', items: [] })
  }
  dialogVisible.value = true
}

function addItem() {
  form.items.push({ childMaterialId: materials.value[0]?.id || 0, quantity: 1, lossRate: 0, remark: '' })
}

async function submitForm() {
  if (form.id) {
    await updateBom(form)
  } else {
    await addBom(form)
  }
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadData()
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('确认删除该 BOM？', '提示', { type: 'warning' })
  await deleteBom([id])
  ElMessage.success('删除成功')
  loadData()
}

onMounted(async () => {
  const mRes = await getMaterialList()
  materials.value = mRes.data || []
  loadData()
})
</script>
