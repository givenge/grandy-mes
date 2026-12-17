<template>
  <main class="dashboard">
    <PageHeading title="控制台">
      <el-button v-if="canAgent" type="primary" plain :loading="inspecting" @click="handleRunInspection">
        一键巡检
      </el-button>
      <el-button :icon="Refresh" :loading="loading" @click="loadDashboard">刷新</el-button>
    </PageHeading>

    <!-- KPI 指标卡（严格按菜单权限展示） -->
    <section v-if="kpiCards.length" class="kpi-grid">
      <router-link
        v-for="card in kpiCards"
        :key="card.key"
        :to="card.to"
        class="kpi-card"
        :class="card.tone"
      >
        <div class="kpi-top">
          <span class="kpi-label">{{ card.label }}</span>
          <span class="kpi-icon"><el-icon><component :is="card.icon" /></el-icon></span>
        </div>
        <div class="kpi-value">{{ card.value }}</div>
        <div class="kpi-sub">{{ card.sub }}</div>
      </router-link>
    </section>

    <!-- 图表区（按权限动态展示） -->
    <section v-if="hasAnyChart" class="chart-grid">
      <div v-if="canWorkOrder" class="panel-card panel-wide">
        <div class="panel-head">
          <h3>工单执行进度</h3>
          <router-link class="panel-link" to="/mes/workOrder">全部工单</router-link>
        </div>
        <div ref="orderBarRef" class="chart-box" />
      </div>

      <div v-if="canWorkOrder" class="panel-card">
        <div class="panel-head">
          <h3>工单状态分布</h3>
        </div>
        <div ref="orderPieRef" class="chart-box" />
      </div>

      <div v-if="canEquipment" class="panel-card">
        <div class="panel-head">
          <h3>设备状态分布</h3>
          <router-link class="panel-link" to="/mes/equipment">设备运维</router-link>
        </div>
        <div ref="equipmentPieRef" class="chart-box" />
      </div>

      <div v-if="canQuality" class="panel-card panel-wide">
        <div class="panel-head">
          <h3>质检合格统计</h3>
          <router-link class="panel-link" to="/mes/quality">质检记录</router-link>
        </div>
        <div ref="qualityBarRef" class="chart-box" />
      </div>
    </section>

    <!-- 待办与预警列表（按权限展示） -->
    <section v-if="canException || canInventory" class="alert-grid">
      <div v-if="canException" class="panel-card">
        <div class="panel-head">
          <h3>待处理生产异常</h3>
          <router-link class="panel-link" to="/mes/exception">前往处理</router-link>
        </div>
        <el-table :data="openExceptions" size="small" max-height="240">
          <el-table-column prop="exceptionNo" label="编号" width="145" />
          <el-table-column prop="title" label="标题" min-width="150" show-overflow-tooltip />
          <el-table-column prop="severity" label="等级" width="84">
            <template #default="{ row }">
              <el-tag
                size="small"
                :type="row.severity === 'CRITICAL' || row.severity === 'HIGH' ? 'danger' : 'warning'"
              >
                {{ row.severity }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="84">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === 'HANDLING' ? 'warning' : 'danger'">
                {{ row.status === 'HANDLING' ? '处理中' : '待处理' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div v-if="canInventory" class="panel-card">
        <div class="panel-head">
          <h3>线边低库存预警</h3>
          <router-link class="panel-link" to="/mes/inventory">前往补料</router-link>
        </div>
        <el-table :data="lowStocks" size="small" max-height="240">
          <el-table-column prop="materialCode" label="物料编码" width="130" />
          <el-table-column prop="materialName" label="物料名称" min-width="140" show-overflow-tooltip />
          <el-table-column prop="location" label="库位" width="90" />
          <el-table-column label="当前 / 安全" width="120">
            <template #default="{ row }">
              <span class="stock-danger">{{ row.qty }}</span> / {{ row.safetyStock }}
            </template>
          </el-table-column>
        </el-table>
      </div>
    </section>

    <!-- 快捷入口（完全复用菜单权限） -->
    <section v-if="visibleQuickLinks.length" class="panel-card">
      <div class="panel-head">
        <h3>快捷入口</h3>
      </div>
      <nav class="quick-links" aria-label="快捷入口">
        <router-link
          v-for="item in visibleQuickLinks"
          :key="item.to"
          class="quick-link"
          :to="item.to"
        >
          <span class="quick-link__icon">
            <el-icon><component :is="item.icon" /></el-icon>
          </span>
          <span class="quick-link__label">{{ item.label }}</span>
          <el-icon class="quick-link__arrow"><ArrowRight /></el-icon>
        </router-link>
      </nav>
    </section>

    <el-dialog v-model="inspectionDialog" title="MES 全厂智能巡检简报" width="680px">
      <div v-if="inspectionBrief">
        <div style="display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 14px">
          <el-tag :type="inspectionBrief.riskLevel === 'HIGH' ? 'danger' : inspectionBrief.riskLevel === 'MEDIUM' ? 'warning' : 'success'" effect="dark">
            风险等级 {{ inspectionBrief.riskLevel }}
          </el-tag>
          <el-tag type="info">延期派工 {{ inspectionBrief.overdueDispatchCount }}</el-tag>
          <el-tag type="info">未闭环异常 {{ inspectionBrief.openExceptionCount }}</el-tag>
          <el-tag type="info">故障设备 {{ inspectionBrief.faultEquipmentCount }}</el-tag>
          <el-tag type="info">低库存 {{ inspectionBrief.lowStockCount }}</el-tag>
          <el-tag type="primary">平均 OEE {{ inspectionBrief.avgOee }}%</el-tag>
        </div>
        <div style="line-height: 1.75; color: #303133" v-html="renderMarkdown(inspectionBrief.markdown)"></div>
      </div>
      <template #footer>
        <el-button type="primary" @click="inspectionDialog = false">关闭</el-button>
      </template>
    </el-dialog>
  </main>
</template>

<script setup lang="ts">
import { computed, ref, nextTick, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts/core'
import { BarChart, PieChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { Refresh, ArrowRight } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import PageHeading from '@/components/PageHeading.vue'
import { renderMarkdown } from '@/utils/markdown'
import { hasMenuPath, hasPermission } from '@/utils/permission'
import { getUnreadCount } from '@/api/message'
import {
  getProductionSummary,
  getWorkOrderList,
  getExceptionPage,
  getEquipmentList,
  getInventoryPage,
  getQualityPage,
  runPlantInspection
} from '@/api/mes'
import type {
  MesWorkOrder,
  MesExceptionRecord,
  MesEquipment,
  MesInventory,
  MesQualityRecord,
  InspectionBriefResult
} from '@/types/mes'

echarts.use([BarChart, PieChart, GridComponent, TooltipComponent, LegendComponent, CanvasRenderer])

const canWorkOrder = computed(() => hasMenuPath('/mes/workOrder'))
const canException = computed(() => hasMenuPath('/mes/exception'))
const canEquipment = computed(() => hasMenuPath('/mes/equipment'))
const canInventory = computed(() => hasMenuPath('/mes/inventory'))
const canQuality = computed(() => hasMenuPath('/mes/quality'))
const canMessage = computed(() => hasMenuPath('/system/message'))
const canAgent = computed(() => hasPermission('mes:agent:chat') || hasMenuPath('/mes/agent'))
const hasAnyChart = computed(() => canWorkOrder.value || canEquipment.value || canQuality.value)

const loading = ref(false)
const inspecting = ref(false)
const inspectionDialog = ref(false)
const inspectionBrief = ref<InspectionBriefResult | null>(null)

async function handleRunInspection() {
  inspecting.value = true
  try {
    const res = await runPlantInspection()
    inspectionBrief.value = res.data
    inspectionDialog.value = true
    ElMessage.success('巡检简报已生成并同步推送至消息中心')
  } finally {
    inspecting.value = false
  }
}
const unreadCount = ref(0)
const summary = ref<Record<string, unknown>>({})
const workOrders = ref<MesWorkOrder[]>([])
const openExceptions = ref<MesExceptionRecord[]>([])
const equipments = ref<MesEquipment[]>([])
const lowStocks = ref<MesInventory[]>([])
const qualityRecords = ref<MesQualityRecord[]>([])

const orderBarRef = ref<HTMLElement | null>(null)
const orderPieRef = ref<HTMLElement | null>(null)
const equipmentPieRef = ref<HTMLElement | null>(null)
const qualityBarRef = ref<HTMLElement | null>(null)
const charts: echarts.ECharts[] = []

const kpiCards = computed(() => {
  const cards: Array<{ key: string; label: string; value: string; sub: string; icon: string; to: string; tone?: string }> = []
  if (canWorkOrder.value) {
    const total = Number(summary.value.totalOrders ?? workOrders.value.length)
    const dist = (summary.value.statusDistribution as Record<string, number>) || {}
    const inProgress = Number(dist.IN_PROGRESS ?? 0)
    const yieldRate = summary.value.yieldRatePercent !== undefined ? `${summary.value.yieldRatePercent}%` : '--'
    cards.push({
      key: 'orders',
      label: '生产工单',
      value: String(total),
      sub: `生产中 ${inProgress} · 良率 ${yieldRate}`,
      icon: 'Tickets',
      to: '/mes/workOrder',
      tone: 'tone-blue'
    })
  }
  if (canException.value) {
    const count = openExceptions.value.length
    cards.push({
      key: 'exceptions',
      label: '未关闭异常',
      value: String(count),
      sub: count > 0 ? '需及时响应处理' : '当前无未闭环异常',
      icon: 'Warning',
      to: '/mes/exception',
      tone: count > 0 ? 'tone-red' : 'tone-green'
    })
  }
  if (canEquipment.value) {
    const total = equipments.value.length
    const running = equipments.value.filter((e) => e.status === 'RUNNING').length
    const fault = equipments.value.filter((e) => e.status === 'FAULT').length
    cards.push({
      key: 'equipment',
      label: '设备运行',
      value: `${running}/${total}`,
      sub: fault > 0 ? `故障 ${fault} 台` : '设备状态正常',
      icon: 'Cpu',
      to: '/mes/equipment',
      tone: fault > 0 ? 'tone-amber' : 'tone-green'
    })
  }
  if (canInventory.value) {
    const count = lowStocks.value.length
    cards.push({
      key: 'inventory',
      label: '低库存预警',
      value: String(count),
      sub: count > 0 ? '低于安全库存物料' : '线边库存充足',
      icon: 'TakeawayBox',
      to: '/mes/inventory',
      tone: count > 0 ? 'tone-amber' : 'tone-green'
    })
  }
  if (canMessage.value) {
    cards.push({
      key: 'message',
      label: '未读消息',
      value: String(unreadCount.value),
      sub: '告警与系统通知',
      icon: 'Bell',
      to: '/system/message',
      tone: 'tone-slate'
    })
  }
  return cards
})

const allQuickLinks = [
  { to: '/mes/agent', label: 'AI 智能助手', icon: 'ChatDotRound' },
  { to: '/mes/workOrder', label: '生产工单', icon: 'Tickets' },
  { to: '/mes/workReport', label: '工序报工', icon: 'Finished' },
  { to: '/mes/quality', label: '质检记录', icon: 'Checked' },
  { to: '/mes/exception', label: '生产异常', icon: 'Warning' },
  { to: '/mes/equipment', label: '设备运维', icon: 'Cpu' },
  { to: '/mes/inventory', label: '线边库存', icon: 'TakeawayBox' },
  { to: '/mes/material', label: '物料管理', icon: 'Goods' },
  { to: '/system/user', label: '用户管理', icon: 'User' },
  { to: '/system/role', label: '角色管理', icon: 'UserFilled' }
]

const visibleQuickLinks = computed(() =>
  allQuickLinks.filter((item) => hasMenuPath(item.to))
)

function disposeCharts() {
  while (charts.length) {
    charts.pop()?.dispose()
  }
}

function initChart(el: HTMLElement | null, option: echarts.EChartsCoreOption) {
  if (!el) return
  const instance = echarts.init(el)
  instance.setOption(option)
  charts.push(instance)
}

function renderCharts() {
  disposeCharts()

  if (canWorkOrder.value) {
    const topOrders = workOrders.value.slice(0, 6)
    initChart(orderBarRef.value, {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { top: 0, right: 0, itemWidth: 10, itemHeight: 10 },
      grid: { left: 12, right: 16, top: 34, bottom: 8, containLabel: true },
      xAxis: { type: 'category', data: topOrders.map((o) => o.orderNo.slice(-6)) },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f1f5f9' } } },
      series: [
        { name: '计划量', type: 'bar', barMaxWidth: 20, itemStyle: { color: '#cbd5e1', borderRadius: [4, 4, 0, 0] }, data: topOrders.map((o) => o.planQty) },
        { name: '完工量', type: 'bar', barMaxWidth: 20, itemStyle: { color: '#2563eb', borderRadius: [4, 4, 0, 0] }, data: topOrders.map((o) => o.completedQty) },
        { name: '报废量', type: 'bar', barMaxWidth: 20, itemStyle: { color: '#ef4444', borderRadius: [4, 4, 0, 0] }, data: topOrders.map((o) => o.scrapQty) }
      ]
    })

    const dist = (summary.value.statusDistribution as Record<string, number>) || {}
    const statusMeta: Record<string, { label: string; color: string }> = {
      DRAFT: { label: '草稿', color: '#94a3b8' },
      RELEASED: { label: '已下达', color: '#3b82f6' },
      IN_PROGRESS: { label: '生产中', color: '#f59e0b' },
      COMPLETED: { label: '已完工', color: '#10b981' },
      CLOSED: { label: '已关闭', color: '#64748b' }
    }
    const orderKeys = ['IN_PROGRESS', 'RELEASED', 'COMPLETED', 'DRAFT', 'CLOSED']
    const pieData = orderKeys
      .filter((k) => Number(dist[k] || 0) > 0)
      .map((k) => ({
        name: statusMeta[k]?.label || k,
        value: Number(dist[k]),
        itemStyle: { color: statusMeta[k]?.color || '#94a3b8' }
      }))
    initChart(orderPieRef.value, {
      tooltip: { trigger: 'item' },
      legend: { bottom: 0, itemWidth: 10, itemHeight: 10 },
      series: [
        {
          type: 'pie',
          radius: ['46%', '72%'],
          center: ['50%', '44%'],
          itemStyle: { borderRadius: 4, borderColor: '#fff', borderWidth: 2 },
          label: { show: false },
          data: pieData
        }
      ]
    })
  }

  if (canEquipment.value) {
    const eqStatusMeta: Record<string, { label: string; color: string }> = {
      RUNNING: { label: '运行', color: '#10b981' },
      IDLE: { label: '空闲', color: '#94a3b8' },
      MAINTENANCE: { label: '维保', color: '#f59e0b' },
      FAULT: { label: '故障', color: '#ef4444' }
    }
    const counts: Record<string, number> = {}
    for (const eq of equipments.value) {
      counts[eq.status] = (counts[eq.status] || 0) + 1
    }
    const eqKeys = ['RUNNING', 'IDLE', 'MAINTENANCE', 'FAULT']
    const eqPieData = eqKeys
      .filter((k) => Number(counts[k] || 0) > 0)
      .map((k) => ({
        name: eqStatusMeta[k].label,
        value: counts[k],
        itemStyle: { color: eqStatusMeta[k].color }
      }))
    initChart(equipmentPieRef.value, {
      tooltip: { trigger: 'item' },
      legend: { bottom: 0, itemWidth: 10, itemHeight: 10 },
      series: [
        {
          type: 'pie',
          radius: ['46%', '72%'],
          center: ['50%', '44%'],
          itemStyle: { borderRadius: 4, borderColor: '#fff', borderWidth: 2 },
          label: { show: false },
          data: eqPieData
        }
      ]
    })
  }

  if (canQuality.value) {
    const types = ['IQC', 'IPQC', 'FQC']
    const passData = types.map((t) =>
      qualityRecords.value.filter((q) => q.inspectType === t).reduce((sum, q) => sum + Number(q.qualifiedQty || 0), 0)
    )
    const failData = types.map((t) =>
      qualityRecords.value.filter((q) => q.inspectType === t).reduce((sum, q) => sum + Number(q.unqualifiedQty || 0), 0)
    )
    initChart(qualityBarRef.value, {
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { top: 0, right: 0, itemWidth: 10, itemHeight: 10 },
      grid: { left: 12, right: 16, top: 34, bottom: 8, containLabel: true },
      xAxis: { type: 'category', data: types },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f1f5f9' } } },
      series: [
        { name: '合格数', type: 'bar', barMaxWidth: 28, itemStyle: { color: '#10b981', borderRadius: [4, 4, 0, 0] }, data: passData },
        { name: '不良数', type: 'bar', barMaxWidth: 28, itemStyle: { color: '#f97316', borderRadius: [4, 4, 0, 0] }, data: failData }
      ]
    })
  }
}

async function loadDashboard() {
  loading.value = true
  try {
    const tasks: Promise<void>[] = []

    if (canMessage.value) {
      tasks.push(
        getUnreadCount().then((res) => {
          unreadCount.value = res.data || 0
        })
      )
    }
    if (canWorkOrder.value) {
      tasks.push(
        Promise.all([getProductionSummary(), getWorkOrderList()]).then(([sRes, oRes]) => {
          summary.value = sRes.data || {}
          workOrders.value = oRes.data || []
        })
      )
    }
    if (canException.value) {
      tasks.push(
        getExceptionPage({ pageNum: 1, pageSize: 20 }).then((res) => {
          openExceptions.value = (res.data.rows || []).filter((e) => e.status !== 'CLOSED')
        })
      )
    }
    if (canEquipment.value) {
      tasks.push(
        getEquipmentList().then((res) => {
          equipments.value = res.data || []
        })
      )
    }
    if (canInventory.value) {
      tasks.push(
        getInventoryPage({ pageNum: 1, pageSize: 100 }).then((res) => {
          lowStocks.value = (res.data.rows || []).filter(
            (inv) => inv.safetyStock != null && inv.qty < inv.safetyStock
          )
        })
      )
    }
    if (canQuality.value) {
      tasks.push(
        getQualityPage({ pageNum: 1, pageSize: 100 }).then((res) => {
          qualityRecords.value = res.data.rows || []
        })
      )
    }

    await Promise.allSettled(tasks)
    await nextTick()
    renderCharts()
  } finally {
    loading.value = false
  }
}

function handleResize() {
  charts.forEach((c) => c.resize())
}

onMounted(() => {
  loadDashboard()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  disposeCharts()
})
</script>

<style scoped>
.dashboard {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
  gap: 14px;
}

.kpi-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 18px 20px;
  border-radius: 12px;
  border: 1px solid var(--color-border);
  background: var(--color-background-surface);
  color: inherit;
  text-decoration: none;
  transition: transform 0.16s ease, border-color 0.16s ease, box-shadow 0.16s ease;
}

.kpi-card:hover {
  transform: translateY(-2px);
  border-color: #cbd5e1;
  box-shadow: 0 6px 18px rgba(15, 23, 42, 0.05);
}

.kpi-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.kpi-label {
  font-size: 13px;
  font-weight: 550;
  color: var(--color-text-secondary);
}

.kpi-icon {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  display: inline-grid;
  place-items: center;
  font-size: 16px;
  background: #f1f5f9;
  color: #475569;
}

.tone-blue .kpi-icon {
  background: #eff6ff;
  color: #2563eb;
}

.tone-red .kpi-icon {
  background: #fef2f2;
  color: #dc2626;
}

.tone-amber .kpi-icon {
  background: #fffbeb;
  color: #d97706;
}

.tone-green .kpi-icon {
  background: #ecfdf5;
  color: #059669;
}

.kpi-value {
  font-size: 28px;
  font-weight: 700;
  letter-spacing: -0.03em;
  color: var(--color-text-primary);
  line-height: 1.1;
}

.tone-red .kpi-value {
  color: #dc2626;
}

.kpi-sub {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.chart-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.panel-wide {
  grid-column: span 2;
}

.alert-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.panel-card {
  background: var(--color-background-surface);
  border: 1px solid var(--color-border);
  border-radius: 12px;
  padding: 16px 18px;
  min-width: 0;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.panel-head h3 {
  margin: 0;
  font-size: 14.5px;
  font-weight: 630;
  color: var(--color-text-primary);
}

.panel-link {
  font-size: 12.5px;
  color: var(--color-accent);
  text-decoration: none;
}

.panel-link:hover {
  text-decoration: underline;
}

.chart-box {
  width: 100%;
  height: 240px;
}

.stock-danger {
  color: #dc2626;
  font-weight: 650;
}

.quick-links {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(176px, 1fr));
  gap: 10px;
}

.quick-link {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  border: 1px solid var(--color-border);
  border-radius: 10px;
  background: #fafafa;
  color: inherit;
  text-decoration: none;
  transition: border-color 0.15s, background-color 0.15s, transform 0.15s;
}

.quick-link:hover {
  border-color: #93c5fd;
  background: #f0f7ff;
  transform: translateY(-1px);
}

.quick-link__icon {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: #ffffff;
  color: var(--color-accent);
  display: inline-grid;
  place-items: center;
  font-size: 15px;
  flex-shrink: 0;
}

.quick-link__label {
  flex: 1;
  font-size: 13px;
  font-weight: 560;
  color: var(--color-text-primary);
}

.quick-link__arrow {
  font-size: 13px;
  color: #94a3b8;
}

@media (max-width: 1100px) {
  .chart-grid,
  .alert-grid {
    grid-template-columns: 1fr;
  }

  .panel-wide {
    grid-column: span 1;
  }
}
</style>
