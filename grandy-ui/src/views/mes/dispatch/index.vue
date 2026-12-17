<template>
  <div class="dispatch-page">
    <PageHeading title="排产与派工" />

    <el-card class="toolbar-card">
      <div class="toolbar-row">
        <div class="kpi-tags">
          <el-tag type="info">总任务 {{ summary.total }}</el-tag>
          <el-tag type="warning">待开工 {{ summary.pending }}</el-tag>
          <el-tag type="primary">执行中 {{ summary.inProgress }}</el-tag>
          <el-tag type="success">已完工 {{ summary.completed }}</el-tag>
          <el-tag v-if="summary.overdueCount > 0" type="danger" effect="dark">
            延期预警 {{ summary.overdueCount }}
          </el-tag>
        </div>
        <div class="actions">
          <el-select v-model="filterStatus" placeholder="全部状态" clearable style="width: 130px" @change="loadData">
            <el-option label="待开工" value="PENDING" />
            <el-option label="执行中" value="IN_PROGRESS" />
            <el-option label="已暂停" value="PAUSED" />
            <el-option label="已完工" value="COMPLETED" />
          </el-select>
          <el-button v-permission="'mes:dispatch:add'" type="success" plain @click="openAutoSchedule">工单自动排产</el-button>
          <el-button v-permission="'mes:dispatch:add'" type="primary" @click="openDialog()">新增派工</el-button>
          <el-button @click="loadData">刷新</el-button>
        </div>
      </div>
    </el-card>

    <el-card class="gantt-card" v-loading="loading">
      <template #header>
        <div class="card-header">
          <span>工位排产甘特图</span>
          <div class="legend">
            <span class="dot pending"></span>待开工
            <span class="dot running"></span>执行中
            <span class="dot paused"></span>暂停
            <span class="dot done"></span>已完工
            <span class="dot overdue"></span>延期预警
          </div>
        </div>
      </template>
      <div ref="ganttRef" class="gantt-chart"></div>
    </el-card>

    <el-card v-loading="loading">
      <template #header>
        <span>派工任务明细</span>
      </template>
      <el-table :data="tasks" stripe>
        <el-table-column prop="taskNo" label="派工单号" width="165" />
        <el-table-column prop="orderNo" label="生产工单" width="150" />
        <el-table-column prop="materialName" label="产品" min-width="140" show-overflow-tooltip />
        <el-table-column prop="processName" label="工序" width="120" />
        <el-table-column prop="stationName" label="工位" width="130" />
        <el-table-column prop="shiftName" label="班次" width="75" />
        <el-table-column prop="operatorName" label="操作员" width="90" />
        <el-table-column label="进度" width="115">
          <template #default="{ row }">
            <span>{{ row.completedQty }} / {{ row.planQty }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="planStartTime" label="计划开始" width="160" />
        <el-table-column prop="planEndTime" label="计划结束" width="160" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
            <el-tag v-if="row.overdue" type="danger" effect="dark" size="small" style="margin-left: 4px">延期</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.sopTitle || row.sopContent || row.sopUrl" link type="info" @click="openSop(row)">
              SOP
            </el-button>
            <el-button
              v-if="row.status === 'PENDING' || row.status === 'PAUSED'"
              v-permission="'mes:dispatch:edit'"
              link
              type="primary"
              @click="handleStart(row.id)"
            >
              开工
            </el-button>
            <el-button v-if="row.status === 'IN_PROGRESS'" v-permission="'mes:dispatch:edit'" link type="warning" @click="handlePause(row.id)">
              暂停
            </el-button>
            <el-button v-if="row.status !== 'COMPLETED'" v-permission="'mes:dispatch:edit'" link type="success" @click="handleComplete(row.id)">
              完工
            </el-button>
            <el-button v-permission="'mes:dispatch:remove'" link type="danger" @click="handleDelete(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 工单自动排产 -->
    <el-dialog v-model="autoDialog" title="按工艺路线自动排产" width="460px">
      <el-form :model="autoForm" label-width="95px">
        <el-form-item label="生产工单" required>
          <el-select v-model="autoForm.workOrderId" filterable style="width: 100%">
            <el-option
              v-for="o in orders"
              :key="o.id"
              :label="`${o.orderNo} (${o.materialName || ''})`"
              :value="o.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="班次">
          <el-select v-model="autoForm.shiftName" style="width: 100%">
            <el-option label="白班" value="白班" />
            <el-option label="中班" value="中班" />
            <el-option label="夜班" value="夜班" />
          </el-select>
        </el-form-item>
        <el-form-item label="排产起始">
          <el-date-picker
            v-model="autoForm.startTime"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="autoDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAutoSchedule">生成派工</el-button>
      </template>
    </el-dialog>

    <!-- 手动新增派工 -->
    <el-dialog v-model="dialogVisible" title="新增派工任务" width="540px">
      <el-form :model="form" label-width="95px">
        <el-form-item label="生产工单" required>
          <el-select v-model="form.workOrderId" filterable style="width: 100%">
            <el-option
              v-for="o in orders"
              :key="o.id"
              :label="`${o.orderNo} (${o.materialName || ''})`"
              :value="o.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="工序" required>
          <el-select v-model="form.processId" filterable style="width: 100%">
            <el-option v-for="p in processes" :key="p.id" :label="`${p.processCode} ${p.processName}`" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="工位">
          <el-select v-model="form.workstationId" clearable filterable style="width: 100%">
            <el-option v-for="s in stations" :key="s.id" :label="`${s.stationCode} ${s.stationName}`" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="班次">
          <el-select v-model="form.shiftName" style="width: 100%">
            <el-option label="白班" value="白班" />
            <el-option label="中班" value="中班" />
            <el-option label="夜班" value="夜班" />
          </el-select>
        </el-form-item>
        <el-form-item label="操作员">
          <el-input v-model="form.operatorName" />
        </el-form-item>
        <el-form-item label="计划数量">
          <el-input-number v-model="form.planQty" :min="1" :precision="2" />
        </el-form-item>
        <el-form-item label="计划开始" required>
          <el-date-picker
            v-model="form.planStartTime"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="计划结束" required>
          <el-date-picker
            v-model="form.planEndTime"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="优先级">
          <el-input-number v-model="form.priority" :min="1" :max="9" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <!-- 电子 SOP 预览 -->
    <el-dialog v-model="sopDialog" :title="activeSop.title || '电子作业指导书 (SOP)'" width="620px">
      <div v-if="activeSop.url" style="margin-bottom: 12px">
        <el-link :href="activeSop.url" target="_blank" type="primary">打开 SOP 附件链接</el-link>
      </div>
      <div class="sop-markdown" v-html="renderMarkdown(activeSop.content || '暂无 SOP 正文')"></div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as echarts from 'echarts'
import PageHeading from '@/components/PageHeading.vue'
import { renderMarkdown } from '@/utils/markdown'
import {
  getDispatchGantt,
  autoScheduleWorkOrder,
  addDispatchTask,
  startDispatchTask,
  pauseDispatchTask,
  completeDispatchTask,
  deleteDispatchTask,
  getWorkOrderList,
  getProcessList,
  getWorkstationList
} from '@/api/mes'
import type { MesDispatchTask, MesProcess, MesWorkOrder, MesWorkstation } from '@/types/mes'

const loading = ref(false)
const submitting = ref(false)
const filterStatus = ref('')
const tasks = ref<MesDispatchTask[]>([])
const workstations = ref<string[]>([])
const summary = reactive({ total: 0, pending: 0, inProgress: 0, paused: 0, completed: 0, overdueCount: 0 })

const orders = ref<MesWorkOrder[]>([])
const processes = ref<MesProcess[]>([])
const stations = ref<MesWorkstation[]>([])

const ganttRef = ref<HTMLElement>()
let ganttChart: echarts.ECharts | null = null

const dialogVisible = ref(false)
const form = reactive<Record<string, unknown>>({
  workOrderId: undefined,
  processId: undefined,
  workstationId: undefined,
  shiftName: '白班',
  operatorName: '',
  planQty: 50,
  planStartTime: '',
  planEndTime: '',
  priority: 5,
  remark: ''
})

const autoDialog = ref(false)
const autoForm = reactive<{ workOrderId?: number; shiftName: string; startTime: string }>({
  workOrderId: undefined,
  shiftName: '白班',
  startTime: ''
})

const sopDialog = ref(false)
const activeSop = reactive({ title: '', url: '', content: '' })

function statusLabel(status: string) {
  const map: Record<string, string> = {
    PENDING: '待开工',
    IN_PROGRESS: '执行中',
    PAUSED: '已暂停',
    COMPLETED: '已完工'
  }
  return map[status] || status
}

function statusTagType(status: string) {
  const map: Record<string, 'info' | 'primary' | 'warning' | 'success'> = {
    PENDING: 'info',
    IN_PROGRESS: 'primary',
    PAUSED: 'warning',
    COMPLETED: 'success'
  }
  return map[status] || 'info'
}

function statusColor(status: string, overdue?: boolean) {
  if (overdue) return '#ef4444'
  if (status === 'IN_PROGRESS') return '#3b82f6'
  if (status === 'COMPLETED') return '#10b981'
  if (status === 'PAUSED') return '#f59e0b'
  return '#94a3b8'
}

function renderGantt() {
  if (!ganttRef.value) return
  if (!ganttChart) {
    ganttChart = echarts.init(ganttRef.value)
  }
  if (!tasks.value.length) {
    ganttChart.clear()
    ganttChart.setOption({
      title: { text: '暂无排产任务', left: 'center', top: 'middle', textStyle: { color: '#909399', fontSize: 14 } }
    })
    return
  }

  const stationList = workstations.value
  const data = tasks.value.map((t) => {
    const yIdx = Math.max(0, stationList.indexOf(t.stationName || '未分配工位'))
    const startMs = new Date(t.planStartTime.replace(' ', 'T')).getTime()
    const endMs = new Date(t.planEndTime.replace(' ', 'T')).getTime()
    return {
      name: `${t.orderNo} · ${t.processName}`,
      value: [yIdx, startMs, endMs, t.completedQty, t.planQty],
      itemStyle: { color: statusColor(t.status, t.overdue) },
      raw: t
    }
  })

  ganttChart.setOption(
    {
      tooltip: {
        formatter: (params: any) => {
          const t: MesDispatchTask = params.data.raw
          return [
            `<b>${t.taskNo}</b> (${statusLabel(t.status)}${t.overdue ? ' · 延期' : ''})`,
            `工单：${t.orderNo || '-'} (${t.materialName || '-'})`,
            `工序 / 工位：${t.processName || '-'} / ${t.stationName || '-'}`,
            `班次 / 操作员：${t.shiftName} / ${t.operatorName || '-'}`,
            `进度：${t.completedQty} / ${t.planQty}`,
            `计划：${t.planStartTime} ~ ${t.planEndTime}`
          ].join('<br/>')
        }
      },
      grid: { left: 140, right: 32, top: 20, bottom: 40 },
      xAxis: {
        type: 'time',
        axisLabel: { formatter: '{MM}-{dd} {HH}:{mm}' }
      },
      yAxis: {
        type: 'category',
        data: stationList,
        inverse: true
      },
      series: [
        {
          type: 'custom',
          renderItem: (_params: any, api: any) => {
            const categoryIndex = api.value(0)
            const start = api.coord([api.value(1), categoryIndex])
            const end = api.coord([api.value(2), categoryIndex])
            const height = Math.min(28, api.size([0, 1])[1] * 0.56)
            const width = Math.max(8, end[0] - start[0])
            const rectShape = echarts.graphic.clipRectByRect(
              { x: start[0], y: start[1] - height / 2, width, height },
              {
                x: _params.coordSys.x,
                y: _params.coordSys.y,
                width: _params.coordSys.width,
                height: _params.coordSys.height
              }
            )
            return (
              rectShape && {
                type: 'rect',
                shape: { ...rectShape, r: 4 },
                style: api.style()
              }
            )
          },
          encode: { x: [1, 2], y: 0 },
          data
        }
      ]
    },
    true
  )
}

async function loadData() {
  loading.value = true
  try {
    const res = await getDispatchGantt(filterStatus.value ? { status: filterStatus.value } : undefined)
    Object.assign(summary, res.data.summary)
    workstations.value = res.data.workstations || []
    tasks.value = res.data.tasks || []
    await nextTick()
    renderGantt()
  } finally {
    loading.value = false
  }
}

function openAutoSchedule() {
  autoForm.workOrderId = orders.value[0]?.id
  autoForm.shiftName = '白班'
  autoForm.startTime = ''
  autoDialog.value = true
}

async function submitAutoSchedule() {
  if (!autoForm.workOrderId) {
    ElMessage.warning('请选择生产工单')
    return
  }
  submitting.value = true
  try {
    const params: Record<string, unknown> = { shiftName: autoForm.shiftName }
    if (autoForm.startTime) params.startTime = autoForm.startTime
    const res = await autoScheduleWorkOrder(autoForm.workOrderId, params)
    ElMessage.success(`已自动生成 ${res.data.length} 条工位派工单`)
    autoDialog.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

function openDialog() {
  const now = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  const fmt = (d: Date) =>
    `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:00`
  const end = new Date(now.getTime() + 4 * 3600 * 1000)
  Object.assign(form, {
    workOrderId: orders.value[0]?.id,
    processId: processes.value[0]?.id,
    workstationId: stations.value[0]?.id,
    shiftName: '白班',
    operatorName: '',
    planQty: 50,
    planStartTime: fmt(now),
    planEndTime: fmt(end),
    priority: 5,
    remark: ''
  })
  dialogVisible.value = true
}

async function submitForm() {
  submitting.value = true
  try {
    await addDispatchTask(form)
    ElMessage.success('派工任务已创建')
    dialogVisible.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

async function handleStart(id: number) {
  await startDispatchTask(id)
  ElMessage.success('已开工')
  loadData()
}

async function handlePause(id: number) {
  await pauseDispatchTask(id)
  ElMessage.success('已暂停')
  loadData()
}

async function handleComplete(id: number) {
  await completeDispatchTask(id)
  ElMessage.success('已完工')
  loadData()
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('确认删除该派工任务？', '提示', { type: 'warning' })
  await deleteDispatchTask([id])
  ElMessage.success('已删除')
  loadData()
}

function openSop(row: MesDispatchTask) {
  activeSop.title = row.sopTitle || `${row.processName} 作业指导书`
  activeSop.url = row.sopUrl || ''
  activeSop.content = row.sopContent || ''
  sopDialog.value = true
}

function onResize() {
  ganttChart?.resize()
}

onMounted(async () => {
  window.addEventListener('resize', onResize)
  const [oRes, pRes, sRes] = await Promise.all([getWorkOrderList(), getProcessList(), getWorkstationList()])
  orders.value = oRes.data || []
  processes.value = pRes.data || []
  stations.value = sRes.data || []
  loadData()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  ganttChart?.dispose()
  ganttChart = null
})
</script>

<style scoped>
.dispatch-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.toolbar-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}

.kpi-tags,
.actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.legend {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  color: #606266;
}

.dot {
  display: inline-block;
  width: 10px;
  height: 10px;
  border-radius: 2px;
  margin-right: 4px;
}

.dot.pending { background: #94a3b8; }
.dot.running { background: #3b82f6; }
.dot.paused { background: #f59e0b; }
.dot.done { background: #10b981; }
.dot.overdue { background: #ef4444; }

.gantt-chart {
  width: 100%;
  height: 280px;
}

.sop-markdown {
  line-height: 1.7;
  color: #303133;
}
</style>
