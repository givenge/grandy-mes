<template>
  <div class="oee-page">
    <PageHeading title="设备 OEE" />

    <el-row :gutter="16">
      <el-col :xs="12" :sm="6">
        <el-card class="kpi-card">
          <div class="kpi-label">综合 OEE</div>
          <div class="kpi-value primary">{{ summary.avgOee }}%</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card class="kpi-card">
          <div class="kpi-label">时间稼动率</div>
          <div class="kpi-value">{{ summary.avgAvailability }}%</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card class="kpi-card">
          <div class="kpi-label">性能稼动率</div>
          <div class="kpi-value">{{ summary.avgPerformance }}%</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card class="kpi-card">
          <div class="kpi-label">良品率 / 停机</div>
          <div class="kpi-value">
            {{ summary.avgQuality }}%
            <span class="kpi-sub">{{ summary.totalDowntimeMinutes }}m</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card>
      <div class="toolbar-row">
        <div class="left-tools">
          <el-date-picker
            v-model="filterDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="全部日期"
            clearable
            @change="loadData"
          />
          <el-tag :type="mqttStatus?.connected ? 'success' : 'info'" effect="plain">
            MQTT: {{ mqttStatus?.connected ? '已连接' : mqttStatus?.enabled ? '重连中' : '未启用' }}
            <span v-if="mqttStatus?.receivedCount"> ({{ mqttStatus.receivedCount }})</span>
          </el-tag>
        </div>
        <div class="right-tools">
          <el-button v-permission="'mes:oee:add'" type="warning" plain @click="openSimDialog">模拟遥测上报</el-button>
          <el-button v-permission="'mes:oee:add'" type="primary" @click="openAddDialog">录入班次 OEE</el-button>
          <el-button @click="loadData">刷新</el-button>
        </div>
      </div>
    </el-card>

    <el-row :gutter="16">
      <el-col :xs="24" :md="14">
        <el-card v-loading="loading">
          <template #header><span>设备 OEE 对比 (%)</span></template>
          <div ref="barRef" class="chart-box"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="10">
        <el-card v-loading="loading">
          <template #header><span>停机原因分布 (分钟)</span></template>
          <div ref="pieRef" class="chart-box"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card v-loading="loading">
      <template #header><span>班次 OEE 明细</span></template>
      <el-table :data="records" stripe>
        <el-table-column prop="recordDate" label="日期" width="115" />
        <el-table-column prop="shiftName" label="班次" width="75" />
        <el-table-column prop="equipmentCode" label="设备编码" width="125" />
        <el-table-column prop="equipmentName" label="设备名称" min-width="150" />
        <el-table-column prop="plannedMinutes" label="计划(分)" width="85" />
        <el-table-column prop="downtimeMinutes" label="停机(分)" width="85" />
        <el-table-column label="停机原因" width="100">
          <template #default="{ row }">{{ reasonLabel(row.downtimeReason) }}</template>
        </el-table-column>
        <el-table-column label="产出(良/总)" width="110">
          <template #default="{ row }">{{ row.goodOutput }} / {{ row.totalOutput }}</template>
        </el-table-column>
        <el-table-column prop="availabilityRate" label="稼动%" width="80" />
        <el-table-column prop="performanceRate" label="性能%" width="80" />
        <el-table-column prop="qualityRate" label="良率%" width="80" />
        <el-table-column label="OEE%" width="90">
          <template #default="{ row }">
            <el-tag :type="row.oeeRate >= 85 ? 'success' : row.oeeRate >= 70 ? 'warning' : 'danger'" size="small">
              {{ row.oeeRate }}%
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sourceType" label="来源" width="80" />
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="danger" @click="handleDelete(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 录入班次 OEE -->
    <el-dialog v-model="addDialog" title="录入班次 OEE" width="520px">
      <el-form :model="addForm" label-width="105px">
        <el-form-item label="设备" required>
          <el-select v-model="addForm.equipmentId" filterable style="width: 100%">
            <el-option v-for="e in equipments" :key="e.id" :label="`${e.equipmentCode} ${e.equipmentName}`" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="统计日期" required>
          <el-date-picker v-model="addForm.recordDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="班次">
          <el-select v-model="addForm.shiftName" style="width: 100%">
            <el-option label="白班" value="白班" />
            <el-option label="中班" value="中班" />
            <el-option label="夜班" value="夜班" />
          </el-select>
        </el-form-item>
        <el-form-item label="计划运行(分)"><el-input-number v-model="addForm.plannedMinutes" :min="1" /></el-form-item>
        <el-form-item label="非计划停机(分)"><el-input-number v-model="addForm.downtimeMinutes" :min="0" /></el-form-item>
        <el-form-item label="停机原因">
          <el-select v-model="addForm.downtimeReason" clearable style="width: 100%">
            <el-option label="设备故障" value="FAULT" />
            <el-option label="模具/品种换型" value="CHANGEOVER" />
            <el-option label="物料短缺" value="MATERIAL" />
            <el-option label="品质异常" value="QUALITY" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="理论节拍(秒/件)"><el-input-number v-model="addForm.idealCycleSec" :min="1" :precision="2" /></el-form-item>
        <el-form-item label="总产出数"><el-input-number v-model="addForm.totalOutput" :min="0" /></el-form-item>
        <el-form-item label="良品数"><el-input-number v-model="addForm.goodOutput" :min="0" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="addForm.remark" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addDialog = false">取消</el-button>
        <el-button type="primary" @click="submitAdd">保存并计算</el-button>
      </template>
    </el-dialog>

    <!-- 模拟 MQTT 遥测上报 -->
    <el-dialog v-model="simDialog" title="模拟设备 MQTT 遥测上报" width="480px">
      <el-form :model="simForm" label-width="105px">
        <el-form-item label="设备编码" required>
          <el-select v-model="simForm.equipmentCode" filterable style="width: 100%">
            <el-option v-for="e in equipments" :key="e.id" :label="`${e.equipmentCode} ${e.equipmentName}`" :value="e.equipmentCode" />
          </el-select>
        </el-form-item>
        <el-form-item label="设备状态">
          <el-select v-model="simForm.status" style="width: 100%">
            <el-option label="运行 (RUNNING)" value="RUNNING" />
            <el-option label="空闲 (IDLE)" value="IDLE" />
            <el-option label="维保 (MAINTENANCE)" value="MAINTENANCE" />
            <el-option label="故障 (FAULT)" value="FAULT" />
          </el-select>
        </el-form-item>
        <el-form-item label="新增产出"><el-input-number v-model="simForm.outputDelta" :min="0" /></el-form-item>
        <el-form-item label="新增良品"><el-input-number v-model="simForm.goodDelta" :min="0" /></el-form-item>
        <el-form-item label="新增停机(分)"><el-input-number v-model="simForm.downtimeDelta" :min="0" /></el-form-item>
        <el-form-item label="停机原因">
          <el-select v-model="simForm.downtimeReason" clearable style="width: 100%">
            <el-option label="设备故障" value="FAULT" />
            <el-option label="换型" value="CHANGEOVER" />
            <el-option label="待料" value="MATERIAL" />
            <el-option label="品质异常" value="QUALITY" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="simDialog = false">取消</el-button>
        <el-button type="primary" @click="submitSim">发送遥测</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as echarts from 'echarts'
import PageHeading from '@/components/PageHeading.vue'
import {
  getOeeDashboard,
  getMqttStatus,
  addOeeRecord,
  deleteOeeRecord,
  simulateMqttTelemetry,
  getEquipmentList
} from '@/api/mes'
import type { MesEquipment, MesEquipmentOee, MqttIngestionStatus } from '@/types/mes'

const loading = ref(false)
const filterDate = ref('')
const records = ref<MesEquipmentOee[]>([])
const equipments = ref<MesEquipment[]>([])
const mqttStatus = ref<MqttIngestionStatus | null>(null)
const summary = reactive({
  recordCount: 0,
  avgAvailability: 0,
  avgPerformance: 0,
  avgQuality: 0,
  avgOee: 0,
  totalDowntimeMinutes: 0
})

const barRef = ref<HTMLElement>()
const pieRef = ref<HTMLElement>()
let barChart: echarts.ECharts | null = null
let pieChart: echarts.ECharts | null = null

const addDialog = ref(false)
const addForm = reactive<Record<string, unknown>>({
  equipmentId: undefined,
  recordDate: new Date().toISOString().slice(0, 10),
  shiftName: '白班',
  plannedMinutes: 480,
  downtimeMinutes: 0,
  downtimeReason: '',
  idealCycleSec: 120,
  totalOutput: 180,
  goodOutput: 176,
  remark: ''
})

const simDialog = ref(false)
const simForm = reactive({
  equipmentCode: '',
  status: 'RUNNING',
  outputDelta: 10,
  goodDelta: 10,
  downtimeDelta: 0,
  downtimeReason: ''
})

function reasonLabel(code?: string) {
  const map: Record<string, string> = {
    FAULT: '设备故障',
    CHANGEOVER: '换型调试',
    MATERIAL: '物料短缺',
    QUALITY: '品质异常',
    OTHER: '其他'
  }
  return code ? map[code] || code : '-'
}

function renderCharts(
  comparison: Array<{ equipmentName: string; oeeRate: number }>,
  downtimeReasons: Array<{ reason: string; minutes: number }>
) {
  if (barRef.value) {
    if (!barChart) barChart = echarts.init(barRef.value)
    barChart.setOption(
      {
        tooltip: { trigger: 'axis', valueFormatter: (v: any) => `${v}%` },
        grid: { left: 48, right: 20, top: 24, bottom: 36 },
        xAxis: { type: 'category', data: comparison.map((c) => c.equipmentName) },
        yAxis: { type: 'value', max: 100, axisLabel: { formatter: '{value}%' } },
        series: [
          {
            type: 'bar',
            barMaxWidth: 42,
            data: comparison.map((c) => ({
              value: c.oeeRate,
              itemStyle: {
                color: c.oeeRate >= 85 ? '#10b981' : c.oeeRate >= 70 ? '#3b82f6' : '#ef4444',
                borderRadius: [4, 4, 0, 0]
              }
            })),
            label: { show: true, position: 'top', formatter: '{c}%' }
          }
        ]
      },
      true
    )
  }

  if (pieRef.value) {
    if (!pieChart) pieChart = echarts.init(pieRef.value)
    pieChart.setOption(
      {
        tooltip: { trigger: 'item', formatter: '{b}: {c} 分钟 ({d}%)' },
        legend: { bottom: 0 },
        series: [
          {
            type: 'pie',
            radius: ['42%', '68%'],
            center: ['50%', '45%'],
            data: downtimeReasons.map((d) => ({ name: reasonLabel(d.reason), value: d.minutes }))
          }
        ]
      },
      true
    )
  }
}

async function loadData() {
  loading.value = true
  try {
    const [dRes, mRes] = await Promise.all([getOeeDashboard(filterDate.value || undefined), getMqttStatus()])
    Object.assign(summary, dRes.data.summary)
    records.value = dRes.data.records || []
    mqttStatus.value = mRes.data
    await nextTick()
    renderCharts(dRes.data.equipmentComparison || [], dRes.data.downtimeReasons || [])
  } finally {
    loading.value = false
  }
}

function openAddDialog() {
  Object.assign(addForm, {
    equipmentId: equipments.value[0]?.id,
    recordDate: new Date().toISOString().slice(0, 10),
    shiftName: '白班',
    plannedMinutes: 480,
    downtimeMinutes: 0,
    downtimeReason: '',
    idealCycleSec: 120,
    totalOutput: 180,
    goodOutput: 176,
    remark: ''
  })
  addDialog.value = true
}

async function submitAdd() {
  await addOeeRecord(addForm)
  ElMessage.success('OEE 记录已保存')
  addDialog.value = false
  loadData()
}

function openSimDialog() {
  simForm.equipmentCode = equipments.value[0]?.equipmentCode || ''
  simForm.status = 'RUNNING'
  simForm.outputDelta = 10
  simForm.goodDelta = 10
  simForm.downtimeDelta = 0
  simForm.downtimeReason = ''
  simDialog.value = true
}

async function submitSim() {
  await simulateMqttTelemetry(simForm)
  ElMessage.success('遥测已接收并重算 OEE')
  simDialog.value = false
  loadData()
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('确认删除该 OEE 记录？', '提示', { type: 'warning' })
  await deleteOeeRecord([id])
  loadData()
}

function onResize() {
  barChart?.resize()
  pieChart?.resize()
}

onMounted(async () => {
  window.addEventListener('resize', onResize)
  const eRes = await getEquipmentList()
  equipments.value = eRes.data || []
  loadData()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  barChart?.dispose()
  pieChart?.dispose()
})
</script>

<style scoped>
.oee-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.kpi-card {
  text-align: center;
}

.kpi-label {
  font-size: 13px;
  color: #606266;
  margin-bottom: 6px;
}

.kpi-value {
  font-size: 26px;
  font-weight: 700;
  color: #303133;
}

.kpi-value.primary {
  color: #2563eb;
}

.kpi-sub {
  font-size: 14px;
  font-weight: 500;
  color: #ef4444;
  margin-left: 6px;
}

.toolbar-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}

.left-tools,
.right-tools {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.chart-box {
  width: 100%;
  height: 260px;
}
</style>
