<template>
  <div>
    <PageHeading title="生产工单" />
    <el-card>
      <el-form :model="query" :inline="true">
        <el-form-item label="工单号">
          <el-input v-model="query.orderNo" clearable />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable style="width: 130px">
            <el-option v-for="(label, val) in statusMap" :key="val" :label="label" :value="val" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">搜索</el-button>
          <el-button @click="resetQuery">重置</el-button>
          <el-button v-permission="'mes:workOrder:add'" type="primary" plain @click="openDialog()">新增工单</el-button>
          <el-button @click="handleExport">导出 Excel</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="orderNo" label="工单编号" width="180" />
        <el-table-column prop="materialName" label="产品物料" min-width="150" />
        <el-table-column prop="workshopName" label="车间" width="120" />
        <el-table-column prop="planQty" label="计划数" width="90" />
        <el-table-column prop="completedQty" label="完工数" width="90" />
        <el-table-column prop="scrapQty" label="报废数" width="90" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)">{{ statusMap[row.status] || row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="priority" label="优先级" width="80">
          <template #default="{ row }">{{ priorityMap[row.priority] || row.priority }}</template>
        </el-table-column>
        <el-table-column label="操作" width="340" fixed="right">
          <template #default="{ row }">
            <el-button link type="info" @click="openKitting(row.id)">齐套检查</el-button>
            <el-button link type="primary" @click="openTraveler(row.id)">流转卡</el-button>
            <el-button v-if="row.status === 'DRAFT'" v-permission="'mes:workOrder:release'" link type="primary" @click="doAction('release', row.id)">下达</el-button>
            <el-button v-if="row.status === 'RELEASED'" v-permission="'mes:workOrder:start'" link type="primary" @click="doAction('start', row.id)">开工</el-button>
            <el-button v-if="row.status === 'IN_PROGRESS'" v-permission="'mes:workOrder:complete'" link type="success" @click="doAction('complete', row.id)">完工</el-button>
            <el-button v-if="row.status !== 'CLOSED'" v-permission="'mes:workOrder:complete'" link type="warning" @click="doAction('close', row.id)">关闭</el-button>
            <el-button v-if="row.status === 'DRAFT' || row.status === 'RELEASED'" v-permission="'mes:workOrder:edit'" link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button v-if="row.status === 'DRAFT'" v-permission="'mes:workOrder:remove'" link type="danger" @click="handleDelete(row.id)">删除</el-button>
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑工单' : '新增工单'" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="产品物料" required>
          <el-select v-model="form.materialId" filterable style="width: 100%">
            <el-option v-for="m in materials" :key="m.id" :label="`${m.materialCode} ${m.materialName}`" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="工艺路线">
          <el-select v-model="form.routeId" clearable filterable style="width: 100%">
            <el-option v-for="r in routes" :key="r.id" :label="`${r.routeCode} ${r.routeName}`" :value="r.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="生产车间">
          <el-select v-model="form.workshopId" clearable style="width: 100%">
            <el-option v-for="w in workshops" :key="w.id" :label="w.workshopName" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="计划数量" required>
          <el-input-number v-model="form.planQty" :min="1" :precision="2" />
        </el-form-item>
        <el-form-item label="优先级">
          <el-radio-group v-model="form.priority">
            <el-radio :value="1">高</el-radio>
            <el-radio :value="2">中</el-radio>
            <el-radio :value="3">低</el-radio>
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

    <el-dialog v-model="kittingDialog" title="BOM 齐套检查" width="780px">
      <div v-loading="kittingLoading" style="min-height: 120px">
        <template v-if="kittingResult">
        <div style="display: flex; flex-wrap: wrap; gap: 10px; align-items: center; margin-bottom: 12px">
          <el-tag type="primary" effect="plain">工单 {{ kittingResult.orderNo }}</el-tag>
          <el-tag type="info" effect="plain">产品 {{ kittingResult.materialName }}</el-tag>
          <el-tag type="info" effect="plain">剩余量 {{ kittingResult.remainingQty }}</el-tag>
          <el-tag v-if="kittingResult.bomCode" type="info" effect="plain">BOM {{ kittingResult.bomCode }} ({{ kittingResult.bomVersion }})</el-tag>
          <el-tag :type="kittingResult.isReady ? 'success' : 'danger'">
            {{ kittingResult.hasBom ? `齐套率 ${kittingResult.kittingRatePercent}%` : '无启用 BOM' }}
          </el-tag>
        </div>
        <el-alert v-if="!kittingResult.hasBom" type="warning" :closable="false" :title="kittingResult.message || '请先维护 BOM'" />
        <el-table v-else :data="kittingResult.items" size="small" border>
          <el-table-column prop="materialCode" label="子物料编码" width="130" />
          <el-table-column prop="materialName" label="子物料名称" min-width="150" />
          <el-table-column prop="unitQty" label="单耗" width="75" />
          <el-table-column prop="lossRate" label="损耗%" width="75" />
          <el-table-column prop="requiredQty" label="需求量" width="95" />
          <el-table-column prop="availableQty" label="可用库存" width="95" />
          <el-table-column prop="shortageQty" label="缺料量" width="95">
            <template #default="{ row }">
              <span :style="{ color: row.shortageQty > 0 ? '#dc2626' : '#16a34a', fontWeight: 600 }">
                {{ row.shortageQty }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="78">
            <template #default="{ row }">
              <el-tag size="small" :type="row.ready ? 'success' : 'danger'">{{ row.ready ? '齐套' : '缺料' }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
        </template>
      </div>
      <template #footer>
        <el-button @click="kittingDialog = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="travelerDialog" title="生产工单流转卡" width="840px">
      <div v-loading="travelerLoading" style="min-height: 160px">
        <div v-if="travelerData" id="traveler-print-area" class="traveler-sheet">
        <div class="traveler-header">
          <div>
            <h2 style="margin: 0 0 6px 0">生产工单流转卡</h2>
            <div style="font-size: 13px; color: #4b5563">
              工单号：<strong>{{ travelerData.order.orderNo }}</strong> ｜ 状态：{{ statusMap[travelerData.order.status] || travelerData.order.status }}
            </div>
          </div>
          <div class="barcode-box" v-html="renderCode128Svg(travelerData.order.orderNo)"></div>
        </div>

        <el-descriptions :column="3" border size="small" style="margin-bottom: 14px">
          <el-descriptions-item label="产品编码">{{ travelerData.order.materialCode }}</el-descriptions-item>
          <el-descriptions-item label="产品名称">{{ travelerData.order.materialName }}</el-descriptions-item>
          <el-descriptions-item label="生产车间">{{ travelerData.order.workshopName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="计划数量">{{ travelerData.order.planQty }} {{ travelerData.order.unit || '' }}</el-descriptions-item>
          <el-descriptions-item label="已完工 / 报废">{{ travelerData.order.completedQty }} / {{ travelerData.order.scrapQty }}</el-descriptions-item>
          <el-descriptions-item label="齐套状态">
            {{ travelerData.kitting.hasBom ? `${travelerData.kitting.kittingRatePercent}%` : '无BOM' }}
          </el-descriptions-item>
        </el-descriptions>

        <h4 style="margin: 10px 0 6px">工艺路线与工序签收</h4>
        <el-table :data="travelerData.steps" size="small" border style="margin-bottom: 14px">
          <el-table-column prop="stepOrder" label="序" width="50" />
          <el-table-column prop="processCode" label="工序编码" width="100" />
          <el-table-column prop="processName" label="工序名称" width="130" />
          <el-table-column prop="sopTitle" label="电子 SOP" min-width="150" />
          <el-table-column label="必检" width="60">
            <template #default="{ row }">{{ row.checkPoint === 1 ? '是' : '否' }}</template>
          </el-table-column>
          <el-table-column label="操作员签字" width="100"><template #default>________</template></el-table-column>
          <el-table-column label="质检判定" width="90"><template #default>□合格 □不合格</template></el-table-column>
        </el-table>

        <h4 v-if="travelerData.kitting.items?.length" style="margin: 10px 0 6px">BOM 领料清单</h4>
        <el-table v-if="travelerData.kitting.items?.length" :data="travelerData.kitting.items" size="small" border>
          <el-table-column prop="materialCode" label="子料编码" width="130" />
          <el-table-column prop="materialName" label="子料名称" min-width="150" />
          <el-table-column prop="requiredQty" label="需求量" width="90" />
          <el-table-column prop="availableQty" label="可用库存" width="90" />
          <el-table-column label="领料批次" width="130"><template #default>____________</template></el-table-column>
        </el-table>
        </div>
      </div>
      <template #footer>
        <el-button @click="travelerDialog = false">关闭</el-button>
        <el-button v-if="travelerData?.zpl" @click="copyZpl">复制 ZPL 标签指令</el-button>
        <el-button type="primary" @click="printTraveler">打印流转卡</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeading from '@/components/PageHeading.vue'
import { renderCode128Svg } from '@/utils/barcode'
import {
  getWorkOrderPage, addWorkOrder, updateWorkOrder, deleteWorkOrder,
  releaseWorkOrder, startWorkOrder, completeWorkOrder, closeWorkOrder, checkWorkOrderKitting,
  exportWorkOrdersExcel, getWorkOrderTraveler,
  getMaterialList, getRouteList, getWorkshopList
} from '@/api/mes'
import type { MesMaterial, MesRoute, MesWorkshop, MesWorkOrder, WorkOrderKittingResult, WorkOrderTravelerResult } from '@/types/mes'

const statusMap: Record<string, string> = {
  DRAFT: '草稿', RELEASED: '已下达', IN_PROGRESS: '生产中', COMPLETED: '已完工', CLOSED: '已关闭'
}
const priorityMap: Record<number, string> = { 1: '高', 2: '中', 3: '低' }

function statusTagType(status: string) {
  if (status === 'IN_PROGRESS') return 'warning'
  if (status === 'COMPLETED') return 'success'
  if (status === 'RELEASED') return 'primary'
  return 'info'
}

const loading = ref(false)
const rows = ref<MesWorkOrder[]>([])
const total = ref(0)
const materials = ref<MesMaterial[]>([])
const routes = ref<MesRoute[]>([])
const workshops = ref<MesWorkshop[]>([])
const dialogVisible = ref(false)
const kittingDialog = ref(false)
const kittingLoading = ref(false)
const kittingResult = ref<WorkOrderKittingResult | null>(null)
const travelerDialog = ref(false)
const travelerLoading = ref(false)
const travelerData = ref<WorkOrderTravelerResult | null>(null)

const query = reactive({ orderNo: '', status: '', pageNum: 1, pageSize: 10 })
const form = reactive<Record<string, unknown>>({
  id: undefined, materialId: undefined, routeId: undefined, workshopId: undefined, planQty: 100, priority: 2, remark: ''
})

async function loadData() {
  loading.value = true
  try {
    const res = await getWorkOrderPage(query)
    rows.value = res.data.rows
    total.value = res.data.totalRowCount
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  query.orderNo = ''
  query.status = ''
  query.pageNum = 1
  loadData()
}

function openDialog(row?: MesWorkOrder) {
  Object.assign(form, row || {
    id: undefined, materialId: materials.value[0]?.id, routeId: undefined, workshopId: undefined, planQty: 100, priority: 2, remark: ''
  })
  dialogVisible.value = true
}

async function submitForm() {
  if (form.id) await updateWorkOrder(form)
  else await addWorkOrder(form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadData()
}

async function doAction(type: 'release' | 'start' | 'complete' | 'close', id: number) {
  if (type === 'release') await releaseWorkOrder(id)
  if (type === 'start') await startWorkOrder(id)
  if (type === 'complete') await completeWorkOrder(id)
  if (type === 'close') await closeWorkOrder(id)
  ElMessage.success('状态已更新')
  loadData()
}

async function openKitting(id: number) {
  kittingResult.value = null
  kittingDialog.value = true
  kittingLoading.value = true
  try {
    const res = await checkWorkOrderKitting(id)
    kittingResult.value = res.data
  } finally {
    kittingLoading.value = false
  }
}

async function handleExport() {
  await exportWorkOrdersExcel({ orderNo: query.orderNo, status: query.status })
}

async function openTraveler(id: number) {
  travelerData.value = null
  travelerDialog.value = true
  travelerLoading.value = true
  try {
    const res = await getWorkOrderTraveler(id)
    travelerData.value = res.data
  } finally {
    travelerLoading.value = false
  }
}

function copyZpl() {
  if (!travelerData.value?.zpl) return
  navigator.clipboard?.writeText(travelerData.value.zpl)
  ElMessage.success('已复制斑马打印机 ZPL 条码指令')
}

function printTraveler() {
  const el = document.getElementById('traveler-print-area')
  if (!el) return
  const win = window.open('', '_blank', 'width=900,height=700')
  if (!win) {
    window.print()
    return
  }
  win.document.write(`<!doctype html><html><head><title>生产工单流转卡</title>
    <style>
      body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; padding: 20px; color: #111827; }
      table { width: 100%; border-collapse: collapse; margin-bottom: 14px; font-size: 12px; }
      th, td { border: 1px solid #d1d5db; padding: 6px 8px; text-align: left; }
      th { background: #f3f4f6; }
      .traveler-header { display: flex; justify-content: space-between; align-items: center; border-bottom: 2px solid #111827; padding-bottom: 10px; margin-bottom: 14px; }
    </style>
  </head><body>${el.innerHTML}</body></html>`)
  win.document.close()
  win.focus()
  setTimeout(() => {
    win.print()
    win.close()
  }, 200)
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('确认删除该工单？', '提示', { type: 'warning' })
  await deleteWorkOrder([id])
  loadData()
}

onMounted(async () => {
  const [mRes, rRes, wRes] = await Promise.all([getMaterialList(), getRouteList(), getWorkshopList()])
  materials.value = mRes.data || []
  routes.value = rRes.data || []
  workshops.value = wRes.data || []
  loadData()
})
</script>

<style scoped>
.traveler-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 2px solid #1f2937;
  padding-bottom: 10px;
  margin-bottom: 14px;
}

.barcode-box {
  line-height: 0;
}
</style>
