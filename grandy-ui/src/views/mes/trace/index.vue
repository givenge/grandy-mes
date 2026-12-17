<template>
  <div class="trace-page">
    <PageHeading title="生产追溯">
      <template #actions>
        <el-button type="primary" plain @click="openDialog()">新增追溯记录</el-button>
      </template>
    </PageHeading>

    <el-card shadow="never">
      <div class="search-bar">
        <el-radio-group v-model="direction">
          <el-radio-button value="BACKWARD">反向追溯（追来源）</el-radio-button>
          <el-radio-button value="FORWARD">正向追溯（追去向）</el-radio-button>
        </el-radio-group>
        <el-input
          v-model="keyword"
          clearable
          class="search-input"
          :placeholder="direction === 'FORWARD' ? '输入原料/关键件批次号（如 LOT-261210）' : '输入成品SN / 生产批次 / 工单号'"
          @keydown.enter="runTrace"
        />
        <el-button type="primary" :loading="searching" @click="runTrace">追溯查询</el-button>
      </div>

      <div v-if="traceResult" class="trace-summary">
        <el-tag type="primary" effect="plain">匹配记录 {{ traceResult.summary.recordCount }}</el-tag>
        <el-tag type="info" effect="plain">涉及 SN {{ traceResult.summary.affectedSnCount }}</el-tag>
        <el-tag type="info" effect="plain">涉及工单 {{ traceResult.summary.affectedOrders.length }}</el-tag>
        <el-tag type="info" effect="plain">关键料批次 {{ traceResult.summary.componentBatches.length }}</el-tag>
        <el-tag :type="traceResult.summary.failRecordCount > 0 ? 'danger' : 'success'" effect="plain">
          不合格环节 {{ traceResult.summary.failRecordCount }}
        </el-tag>
        <el-tag :type="traceResult.summary.relatedExceptionCount > 0 ? 'warning' : 'info'" effect="plain">
          关联异常 {{ traceResult.summary.relatedExceptionCount }}
        </el-tag>
      </div>

      <el-tabs v-if="traceResult" v-model="activeTab">
        <el-tab-pane :label="`追溯链路 (${traceResult.records.length})`" name="records">
          <el-table :data="traceResult.records" size="small">
            <el-table-column prop="traceTime" label="采集时间" width="165" />
            <el-table-column prop="snCode" label="成品 SN" width="195" />
            <el-table-column prop="orderNo" label="工单编号" width="160" />
            <el-table-column prop="materialName" label="产品" min-width="140" />
            <el-table-column prop="processName" label="工序" width="120" />
            <el-table-column prop="stationName" label="工位" width="130" />
            <el-table-column prop="equipmentName" label="设备" width="140" />
            <el-table-column prop="componentMaterialName" label="关键子件" min-width="130" />
            <el-table-column prop="componentBatchNo" label="子件批次" width="130" />
            <el-table-column prop="operatorName" label="操作员" width="90" />
            <el-table-column prop="qcResult" label="判定" width="84">
              <template #default="{ row }">
                <el-tag size="small" :type="row.qcResult === 'PASS' ? 'success' : 'danger'">
                  {{ row.qcResult === 'PASS' ? '合格' : '不合格' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane :label="`关联质检 (${traceResult.qualityRecords.length})`" name="quality">
          <el-table :data="traceResult.qualityRecords" size="small">
            <el-table-column prop="recordNo" label="质检单号" width="170" />
            <el-table-column prop="orderNo" label="工单编号" width="160" />
            <el-table-column prop="inspectType" label="类型" width="84" />
            <el-table-column prop="sampleQty" label="抽检" width="80" />
            <el-table-column prop="unqualifiedQty" label="不良" width="80" />
            <el-table-column prop="result" label="判定" width="84">
              <template #default="{ row }">
                <el-tag size="small" :type="row.result === 'PASS' ? 'success' : 'danger'">
                  {{ row.result === 'PASS' ? '合格' : '不合格' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="defectReason" label="不良原因" min-width="180" />
            <el-table-column prop="inspectTime" label="检验时间" width="165" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane :label="`关联异常 (${traceResult.exceptions.length})`" name="exception">
          <el-table :data="traceResult.exceptions" size="small">
            <el-table-column prop="exceptionNo" label="异常编号" width="170" />
            <el-table-column prop="title" label="标题" min-width="180" />
            <el-table-column prop="severity" label="等级" width="84" />
            <el-table-column prop="status" label="状态" width="90" />
            <el-table-column prop="occurTime" label="发生时间" width="165" />
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-card shadow="never">
      <div class="card-title">最近采集记录</div>
      <el-table :data="rows" v-loading="loading" size="small">
        <el-table-column prop="traceTime" label="采集时间" width="165" />
        <el-table-column prop="snCode" label="成品 SN" width="195">
          <template #default="{ row }">
            <el-button link type="primary" @click="quickTrace('BACKWARD', row.snCode)">{{ row.snCode }}</el-button>
          </template>
        </el-table-column>
        <el-table-column prop="orderNo" label="工单编号" width="160" />
        <el-table-column prop="materialName" label="产品" min-width="140" />
        <el-table-column prop="componentMaterialName" label="关键子件" min-width="130" />
        <el-table-column prop="componentBatchNo" label="子件批次" width="135">
          <template #default="{ row }">
            <el-button v-if="row.componentBatchNo" link type="primary" @click="quickTrace('FORWARD', row.componentBatchNo)">
              {{ row.componentBatchNo }}
            </el-button>
          </template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作员" width="90" />
        <el-table-column prop="qcResult" label="判定" width="84">
          <template #default="{ row }">
            <el-tag size="small" :type="row.qcResult === 'PASS' ? 'success' : 'danger'">
              {{ row.qcResult === 'PASS' ? '合格' : '不合格' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="danger" @click="handleDelete(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" title="新增追溯记录" width="540px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="成品 SN" required><el-input v-model="form.snCode" /></el-form-item>
        <el-form-item label="生产批次"><el-input v-model="form.batchNo" /></el-form-item>
        <el-form-item label="生产工单" required>
          <el-select v-model="form.workOrderId" filterable style="width: 100%" @change="onOrderChange">
            <el-option v-for="o in orders" :key="o.id" :label="`${o.orderNo} (${o.materialName || ''})`" :value="o.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="产品物料" required>
          <el-select v-model="form.materialId" filterable style="width: 100%">
            <el-option v-for="m in materials" :key="m.id" :label="`${m.materialCode} ${m.materialName}`" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="工序">
          <el-select v-model="form.processId" clearable style="width: 100%">
            <el-option v-for="p in processes" :key="p.id" :label="p.processName" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="工位">
          <el-select v-model="form.workstationId" clearable style="width: 100%">
            <el-option v-for="s in stations" :key="s.id" :label="s.stationName" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="设备">
          <el-select v-model="form.equipmentId" clearable style="width: 100%">
            <el-option v-for="e in equipments" :key="e.id" :label="`${e.equipmentCode} ${e.equipmentName}`" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键子件">
          <el-select v-model="form.componentMaterialId" clearable filterable style="width: 100%">
            <el-option v-for="m in materials" :key="m.id" :label="`${m.materialCode} ${m.materialName}`" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="子件批次号"><el-input v-model="form.componentBatchNo" /></el-form-item>
        <el-form-item label="操作员"><el-input v-model="form.operatorName" /></el-form-item>
        <el-form-item label="质检判定">
          <el-radio-group v-model="form.qcResult">
            <el-radio value="PASS">合格</el-radio>
            <el-radio value="FAIL">不合格</el-radio>
          </el-radio-group>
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
  getTracePage,
  searchTrace,
  addTraceRecord,
  deleteTraceRecord,
  getWorkOrderList,
  getMaterialList,
  getProcessList,
  getWorkstationList,
  getEquipmentList
} from '@/api/mes'
import type {
  MesEquipment,
  MesMaterial,
  MesProcess,
  MesTraceRecord,
  MesWorkOrder,
  MesWorkstation,
  TraceSearchResult
} from '@/types/mes'

const direction = ref<'FORWARD' | 'BACKWARD'>('BACKWARD')
const keyword = ref('')
const searching = ref(false)
const traceResult = ref<TraceSearchResult | null>(null)
const activeTab = ref('records')

const loading = ref(false)
const rows = ref<MesTraceRecord[]>([])
const orders = ref<MesWorkOrder[]>([])
const materials = ref<MesMaterial[]>([])
const processes = ref<MesProcess[]>([])
const stations = ref<MesWorkstation[]>([])
const equipments = ref<MesEquipment[]>([])

const dialogVisible = ref(false)
const form = reactive<Record<string, unknown>>({
  snCode: '', batchNo: '', workOrderId: undefined, materialId: undefined, processId: undefined,
  workstationId: undefined, equipmentId: undefined, componentMaterialId: undefined, componentBatchNo: '',
  operatorName: '', qcResult: 'PASS'
})

async function loadRecent() {
  loading.value = true
  try {
    const res = await getTracePage({ pageNum: 1, pageSize: 30 })
    rows.value = res.data.rows || []
  } finally {
    loading.value = false
  }
}

async function runTrace() {
  if (!keyword.value.trim()) {
    ElMessage.warning('请输入查询关键字')
    return
  }
  searching.value = true
  try {
    const res = await searchTrace(direction.value, keyword.value.trim())
    traceResult.value = res.data
    activeTab.value = 'records'
  } finally {
    searching.value = false
  }
}

function quickTrace(dir: 'FORWARD' | 'BACKWARD', kw: string) {
  direction.value = dir
  keyword.value = kw
  runTrace()
}

function openDialog() {
  const firstOrder = orders.value[0]
  Object.assign(form, {
    snCode: '', batchNo: '', workOrderId: firstOrder?.id, materialId: firstOrder?.materialId,
    processId: undefined, workstationId: undefined, equipmentId: undefined,
    componentMaterialId: undefined, componentBatchNo: '', operatorName: '', qcResult: 'PASS'
  })
  dialogVisible.value = true
}

function onOrderChange(orderId: number) {
  const found = orders.value.find((o) => o.id === orderId)
  if (found) form.materialId = found.materialId
}

async function submitForm() {
  await addTraceRecord(form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadRecent()
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('确认删除该追溯记录？', '提示', { type: 'warning' })
  await deleteTraceRecord([id])
  loadRecent()
}

onMounted(async () => {
  const [oRes, mRes, pRes, sRes, eRes] = await Promise.all([
    getWorkOrderList(), getMaterialList(), getProcessList(), getWorkstationList(), getEquipmentList()
  ])
  orders.value = oRes.data || []
  materials.value = mRes.data || []
  processes.value = pRes.data || []
  stations.value = sRes.data || []
  equipments.value = eRes.data || []
  loadRecent()
})
</script>

<style scoped>
.trace-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.search-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

.search-input {
  flex: 1;
  min-width: 260px;
  max-width: 440px;
}

.trace-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 14px 0 8px;
}

.card-title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 10px;
}
</style>
