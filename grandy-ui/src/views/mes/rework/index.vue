<template>
  <div>
    <PageHeading title="返工与 CAPA" />
    <el-card>
      <el-form :model="query" :inline="true">
        <el-form-item label="返工单号">
          <el-input v-model="query.reworkNo" clearable />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable style="width: 120px">
            <el-option label="待处理" value="OPEN" />
            <el-option label="返工中" value="IN_PROGRESS" />
            <el-option label="已闭环" value="CLOSED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">搜索</el-button>
          <el-button v-permission="'mes:rework:add'" type="primary" plain @click="openDialog()">新增返工单</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="reworkNo" label="返工单号" width="165" />
        <el-table-column prop="orderNo" label="生产工单" width="150" />
        <el-table-column prop="materialName" label="产品" min-width="140" />
        <el-table-column prop="defectCode" label="缺陷原因" min-width="160" show-overflow-tooltip />
        <el-table-column label="待返/合格/报废" width="130">
          <template #default="{ row }">{{ row.reworkQty }} / {{ row.completedQty }} / {{ row.scrapQty }}</template>
        </el-table-column>
        <el-table-column prop="rootCause" label="根因分析(RCA)" min-width="160" show-overflow-tooltip />
        <el-table-column prop="correctiveAction" label="纠正措施(CAPA)" min-width="160" show-overflow-tooltip />
        <el-table-column prop="ownerName" label="责任人" width="85" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 'CLOSED' ? 'success' : row.status === 'IN_PROGRESS' ? 'warning' : 'danger'" size="small">
              {{ statusMap[row.status] || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'OPEN'" v-permission="'mes:rework:edit'" link type="primary" @click="handleStart(row.id)">开始返工</el-button>
            <el-button v-if="row.status !== 'CLOSED'" v-permission="'mes:rework:edit'" link type="success" @click="openClose(row)">闭环</el-button>
            <el-button v-permission="'mes:rework:remove'" link type="danger" @click="handleDelete(row.id)">删除</el-button>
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

    <!-- 新增返工单 -->
    <el-dialog v-model="dialogVisible" title="新增返工与 CAPA 单" width="540px">
      <el-form :model="form" label-width="95px">
        <el-form-item label="生产工单" required>
          <el-select v-model="form.workOrderId" filterable style="width: 100%" @change="onOrderChange">
            <el-option v-for="o in orders" :key="o.id" :label="`${o.orderNo} (${o.materialName || ''})`" :value="o.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="待返工数量" required><el-input-number v-model="form.reworkQty" :min="1" :precision="2" /></el-form-item>
        <el-form-item label="缺陷原因"><el-input v-model="form.defectCode" /></el-form-item>
        <el-form-item label="根因分析"><el-input v-model="form.rootCause" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="纠正措施"><el-input v-model="form.correctiveAction" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="责任人"><el-input v-model="form.ownerName" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <!-- 返工与 CAPA 闭环 -->
    <el-dialog v-model="closeDialog" title="返工复检与 CAPA 闭环" width="520px">
      <el-form :model="closeForm" label-width="95px">
        <el-form-item label="返工合格数"><el-input-number v-model="closeForm.completedQty" :min="0" :precision="2" /></el-form-item>
        <el-form-item label="返工报废数"><el-input-number v-model="closeForm.scrapQty" :min="0" :precision="2" /></el-form-item>
        <el-form-item label="根因分析"><el-input v-model="closeForm.rootCause" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="纠正措施"><el-input v-model="closeForm.correctiveAction" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="责任人"><el-input v-model="closeForm.ownerName" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="closeDialog = false">取消</el-button>
        <el-button type="primary" @click="submitClose">确认闭环</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeading from '@/components/PageHeading.vue'
import {
  getReworkPage,
  addReworkOrder,
  startReworkOrder,
  closeReworkOrder,
  deleteReworkOrder,
  getWorkOrderList
} from '@/api/mes'
import type { MesReworkOrder, MesWorkOrder } from '@/types/mes'

const statusMap: Record<string, string> = { OPEN: '待处理', IN_PROGRESS: '返工中', CLOSED: '已闭环' }
const loading = ref(false)
const rows = ref<MesReworkOrder[]>([])
const total = ref(0)
const orders = ref<MesWorkOrder[]>([])

const query = reactive({ reworkNo: '', status: '', pageNum: 1, pageSize: 10 })
const dialogVisible = ref(false)
const form = reactive<Record<string, unknown>>({
  workOrderId: undefined,
  materialId: undefined,
  reworkQty: 1,
  defectCode: '',
  rootCause: '',
  correctiveAction: '',
  ownerName: ''
})

const closeDialog = ref(false)
const closeId = ref<number | null>(null)
const closeForm = reactive({
  completedQty: 0,
  scrapQty: 0,
  rootCause: '',
  correctiveAction: '',
  ownerName: ''
})

async function loadData() {
  loading.value = true
  try {
    const res = await getReworkPage(query)
    rows.value = res.data.rows
    total.value = res.data.totalRowCount
  } finally {
    loading.value = false
  }
}

function onOrderChange(id: number) {
  const o = orders.value.find((x) => x.id === id)
  if (o) form.materialId = o.materialId
}

function openDialog() {
  const first = orders.value[0]
  Object.assign(form, {
    workOrderId: first?.id,
    materialId: first?.materialId,
    reworkQty: 1,
    defectCode: '',
    rootCause: '',
    correctiveAction: '',
    ownerName: ''
  })
  dialogVisible.value = true
}

async function submitForm() {
  await addReworkOrder(form)
  ElMessage.success('返工单已创建')
  dialogVisible.value = false
  loadData()
}

async function handleStart(id: number) {
  await startReworkOrder(id)
  ElMessage.success('已开始返工')
  loadData()
}

function openClose(row: MesReworkOrder) {
  closeId.value = row.id
  Object.assign(closeForm, {
    completedQty: row.reworkQty,
    scrapQty: 0,
    rootCause: row.rootCause || '',
    correctiveAction: row.correctiveAction || '',
    ownerName: row.ownerName || ''
  })
  closeDialog.value = true
}

async function submitClose() {
  if (!closeId.value) return
  await closeReworkOrder(closeId.value, closeForm)
  ElMessage.success('返工与 CAPA 已闭环')
  closeDialog.value = false
  loadData()
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('确认删除该返工单？', '提示', { type: 'warning' })
  await deleteReworkOrder([id])
  loadData()
}

onMounted(async () => {
  const oRes = await getWorkOrderList()
  orders.value = oRes.data || []
  loadData()
})
</script>
