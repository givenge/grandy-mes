<template>
  <div>
    <PageHeading title="生产异常" />
    <el-card>
      <el-form :model="query" :inline="true">
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable style="width: 120px">
            <el-option label="待处理" value="OPEN" />
            <el-option label="处理中" value="HANDLING" />
            <el-option label="已关闭" value="CLOSED" />
          </el-select>
        </el-form-item>
        <el-form-item label="等级">
          <el-select v-model="query.severity" clearable style="width: 120px">
            <el-option label="低" value="LOW" />
            <el-option label="中" value="MEDIUM" />
            <el-option label="高" value="HIGH" />
            <el-option label="紧急" value="CRITICAL" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">搜索</el-button>
          <el-button type="danger" plain @click="openDialog()">上报异常</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="exceptionNo" label="异常编号" width="180" />
        <el-table-column prop="title" label="标题" min-width="160" />
        <el-table-column prop="exceptionType" label="类型" width="100" />
        <el-table-column prop="severity" label="等级" width="90">
          <template #default="{ row }">
            <el-tag :type="row.severity === 'CRITICAL' || row.severity === 'HIGH' ? 'danger' : 'warning'">
              {{ row.severity }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 'CLOSED' ? 'success' : row.status === 'HANDLING' ? 'warning' : 'danger'">
              {{ statusMap[row.status] || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="orderNo" label="关联工单" width="160" />
        <el-table-column prop="occurTime" label="发生时间" width="170" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'OPEN'" link type="primary" @click="openHandle('handle', row.id)">受理</el-button>
            <el-button v-if="row.status !== 'CLOSED'" link type="success" @click="openHandle('close', row.id)">关闭</el-button>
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

    <el-dialog v-model="dialogVisible" title="上报生产异常" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="异常标题" required><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="异常类型">
          <el-select v-model="form.exceptionType" style="width: 100%">
            <el-option label="设备" value="EQUIPMENT" />
            <el-option label="物料" value="MATERIAL" />
            <el-option label="质量" value="QUALITY" />
            <el-option label="工艺" value="PROCESS" />
          </el-select>
        </el-form-item>
        <el-form-item label="严重等级">
          <el-select v-model="form.severity" style="width: 100%">
            <el-option label="低" value="LOW" />
            <el-option label="中" value="MEDIUM" />
            <el-option label="高" value="HIGH" />
            <el-option label="紧急" value="CRITICAL" />
          </el-select>
        </el-form-item>
        <el-form-item label="关联工单">
          <el-select v-model="form.workOrderId" clearable filterable style="width: 100%">
            <el-option v-for="o in orders" :key="o.id" :label="o.orderNo" :value="o.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="详细描述"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="handleDialog" :title="handleMode === 'handle' ? '受理异常' : '关闭异常'" width="460px">
      <el-form :model="handleForm" label-width="80px">
        <el-form-item label="处理人"><el-input v-model="handleForm.handlerName" /></el-form-item>
        <el-form-item label="结论"><el-input v-model="handleForm.handleResult" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleDialog = false">取消</el-button>
        <el-button type="primary" @click="submitHandle">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeading from '@/components/PageHeading.vue'
import { getExceptionPage, addException, handleException, closeException, getWorkOrderList } from '@/api/mes'
import type { MesExceptionRecord, MesWorkOrder } from '@/types/mes'

const statusMap: Record<string, string> = { OPEN: '待处理', HANDLING: '处理中', CLOSED: '已关闭' }
const loading = ref(false)
const rows = ref<MesExceptionRecord[]>([])
const total = ref(0)
const orders = ref<MesWorkOrder[]>([])
const dialogVisible = ref(false)
const handleDialog = ref(false)
const handleMode = ref<'handle' | 'close'>('handle')
const currentId = ref(0)

const query = reactive({ status: '', severity: '', pageNum: 1, pageSize: 10 })
const form = reactive<Record<string, unknown>>({ title: '', exceptionType: 'PROCESS', severity: 'MEDIUM', workOrderId: undefined, description: '' })
const handleForm = reactive({ handlerName: '', handleResult: '' })

async function loadData() {
  loading.value = true
  try {
    const res = await getExceptionPage(query)
    rows.value = res.data.rows
    total.value = res.data.totalRowCount
  } finally {
    loading.value = false
  }
}

function openDialog() {
  Object.assign(form, { title: '', exceptionType: 'PROCESS', severity: 'MEDIUM', workOrderId: undefined, description: '' })
  dialogVisible.value = true
}

async function submitForm() {
  await addException(form)
  ElMessage.success('异常已上报')
  dialogVisible.value = false
  loadData()
}

function openHandle(mode: 'handle' | 'close', id: number) {
  handleMode.value = mode
  currentId.value = id
  handleForm.handlerName = ''
  handleForm.handleResult = ''
  handleDialog.value = true
}

async function submitHandle() {
  if (handleMode.value === 'handle') await handleException(currentId.value, handleForm)
  else await closeException(currentId.value, handleForm)
  ElMessage.success('已更新')
  handleDialog.value = false
  loadData()
}

onMounted(async () => {
  const oRes = await getWorkOrderList()
  orders.value = oRes.data || []
  loadData()
})
</script>
