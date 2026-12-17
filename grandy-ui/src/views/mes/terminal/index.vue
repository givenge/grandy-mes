<template>
  <div class="terminal-page">
    <PageHeading title="工位终端" />

    <!-- 顶部扫码与工位绑定栏 -->
    <el-card class="scan-card">
      <div class="scan-bar">
        <el-input
          ref="scanInputRef"
          v-model="scanCode"
          size="large"
          placeholder="扫描工单号 / SN 条码后回车"
          clearable
          style="flex: 1; min-width: 240px"
          @keyup.enter="handleScan"
        >
          <template #append>
            <el-button type="primary" @click="handleScan">识别</el-button>
          </template>
        </el-input>
        <el-select v-model="selectedStationId" size="large" placeholder="当前工位" style="width: 190px">
          <el-option v-for="s in stations" :key="s.id" :label="`${s.stationCode} ${s.stationName}`" :value="s.id" />
        </el-select>
        <el-input v-model="operatorName" size="large" placeholder="操作员" disabled style="width: 140px" />
      </div>
    </el-card>

    <el-row :gutter="16">
      <!-- 左侧：快捷报工 + 安灯呼叫 -->
      <el-col :xs="24" :lg="13">
        <el-card class="op-card">
          <template #header>
            <div class="card-title-row">
              <span>扫码快捷报工</span>
              <el-tag v-if="activeOrder" type="primary">{{ activeOrder.orderNo }} · {{ activeOrder.materialName }}</el-tag>
            </div>
          </template>

          <el-form label-width="80px" size="large">
            <el-form-item label="工单">
              <el-select v-model="reportForm.workOrderId" filterable style="width: 100%" @change="runPokaYoke">
                <el-option
                  v-for="o in activeOrders"
                  :key="o.id"
                  :label="`${o.orderNo} | ${o.materialName || ''} (${o.completedQty}/${o.planQty})`"
                  :value="o.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="工序">
              <el-select v-model="reportForm.processId" filterable style="width: 100%" @change="runPokaYoke">
                <el-option v-for="p in processes" :key="p.id" :label="`${p.processCode} ${p.processName}`" :value="p.id" />
              </el-select>
            </el-form-item>

            <el-alert
              v-if="pokaCheck && !pokaCheck.allowed"
              :title="pokaCheck.blockedReason"
              type="error"
              show-icon
              :closable="false"
              style="margin-bottom: 14px"
            />
            <el-alert
              v-else-if="pokaCheck && pokaCheck.checkPoint === 1"
              title="必检点工序：报工后需录入质检放行"
              type="warning"
              show-icon
              :closable="false"
              style="margin-bottom: 14px"
            />

            <el-form-item label="产品 SN">
              <el-input v-model="reportForm.snCode" placeholder="选填，填写后同步写入追溯链" clearable />
            </el-form-item>
            <el-form-item label="批次号">
              <el-input v-model="reportForm.batchNo" clearable />
            </el-form-item>

            <el-form-item label="合格数">
              <div class="qty-touch-row">
                <el-input-number v-model="reportForm.qualifiedQty" :min="0" :precision="0" />
                <el-button @click="reportForm.qualifiedQty += 1">+1</el-button>
                <el-button @click="reportForm.qualifiedQty += 10">+10</el-button>
                <el-button @click="reportForm.qualifiedQty += 50">+50</el-button>
              </div>
            </el-form-item>

            <el-form-item label="不良数">
              <div class="qty-touch-row">
                <el-input-number v-model="reportForm.unqualifiedQty" :min="0" :precision="0" />
                <el-button @click="reportForm.unqualifiedQty += 1">+1</el-button>
                <el-button @click="reportForm.unqualifiedQty = 0">清零</el-button>
              </div>
            </el-form-item>

            <el-button
              type="primary"
              size="large"
              class="submit-big-btn"
              :loading="submitting"
              :disabled="pokaCheck !== null && !pokaCheck.allowed"
              @click="submitQuickReport"
            >
              提交报工
            </el-button>
          </el-form>
        </el-card>

        <el-card style="margin-top: 16px">
          <template #header><span>一键安灯呼叫 (Andon)</span></template>
          <div class="andon-grid">
            <el-button type="danger" size="large" class="andon-btn" @click="triggerAndon('EQUIPMENT', '设备故障停机')">
              设备故障
            </el-button>
            <el-button type="warning" size="large" class="andon-btn" @click="triggerAndon('MATERIAL', '工位物料短缺')">
              物料短缺
            </el-button>
            <el-button type="primary" size="large" class="andon-btn" @click="triggerAndon('QUALITY', '首件/过程品质异常')">
              品质异常
            </el-button>
            <el-button type="info" size="large" class="andon-btn" @click="triggerAndon('PROCESS', '工艺参数/SOP支援')">
              工艺支援
            </el-button>
          </div>
        </el-card>
      </el-col>

      <!-- 右侧：实时电子 SOP + 本班快捷记录 -->
      <el-col :xs="24" :lg="11">
        <el-card class="sop-card">
          <template #header>
            <div class="card-title-row">
              <span>{{ pokaCheck?.sopTitle || '当前工序电子 SOP' }}</span>
              <el-link v-if="pokaCheck?.sopUrl" :href="pokaCheck.sopUrl" target="_blank" type="primary">
                附件
              </el-link>
            </div>
          </template>
          <div v-if="pokaCheck?.sopContent" class="sop-body" v-html="renderMarkdown(pokaCheck.sopContent)"></div>
          <el-empty v-else description="选择工序后显示电子作业指导书" :image-size="64" />
        </el-card>

        <el-card style="margin-top: 16px">
          <template #header><span>本次操作记录</span></template>
          <el-table :data="recentLogs" size="small">
            <el-table-column prop="time" label="时间" width="85" />
            <el-table-column prop="type" label="动作" width="80" />
            <el-table-column prop="detail" label="详情" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeading from '@/components/PageHeading.vue'
import { useUserStore } from '@/store/modules/user'
import { renderMarkdown } from '@/utils/markdown'
import {
  getWorkOrderList,
  getProcessList,
  getWorkstationList,
  checkWorkReportPokaYoke,
  addWorkReport,
  addTraceRecord,
  addException
} from '@/api/mes'
import type { MesProcess, MesWorkOrder, MesWorkstation, PokaYokeCheckResult } from '@/types/mes'

const userStore = useUserStore()
const scanInputRef = ref()
const scanCode = ref('')
const operatorName = computed(() => userStore.userInfo?.nickName || userStore.userInfo?.userName || '产线操作员')
const selectedStationId = ref<number | undefined>()

const orders = ref<MesWorkOrder[]>([])
const processes = ref<MesProcess[]>([])
const stations = ref<MesWorkstation[]>([])
const pokaCheck = ref<PokaYokeCheckResult | null>(null)
const submitting = ref(false)
const recentLogs = ref<Array<{ time: string; type: string; detail: string }>>([])

const reportForm = reactive({
  workOrderId: undefined as number | undefined,
  processId: undefined as number | undefined,
  qualifiedQty: 1,
  unqualifiedQty: 0,
  snCode: '',
  batchNo: ''
})

const activeOrders = computed(() =>
  orders.value.filter((o) => o.status === 'RELEASED' || o.status === 'IN_PROGRESS')
)

const activeOrder = computed(() => orders.value.find((o) => o.id === reportForm.workOrderId) || null)

function pushLog(type: string, detail: string) {
  const now = new Date()
  const time = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}:${String(now.getSeconds()).padStart(2, '0')}`
  recentLogs.value.unshift({ time, type, detail })
  if (recentLogs.value.length > 8) recentLogs.value.pop()
}

async function runPokaYoke() {
  if (!reportForm.processId) {
    pokaCheck.value = null
    return
  }
  const res = await checkWorkReportPokaYoke(reportForm.workOrderId, reportForm.processId)
  pokaCheck.value = res.data
}

function handleScan() {
  const code = scanCode.value.trim()
  if (!code) return
  const matchedOrder = orders.value.find((o) => o.orderNo.toUpperCase() === code.toUpperCase())
  if (matchedOrder) {
    reportForm.workOrderId = matchedOrder.id
    ElMessage.success(`已锁定工单 ${matchedOrder.orderNo}`)
    runPokaYoke()
  } else {
    reportForm.snCode = code
    ElMessage.info(`已填入产品 SN: ${code}`)
  }
  scanCode.value = ''
}

async function submitQuickReport() {
  if (!reportForm.workOrderId) {
    ElMessage.warning('请选择或扫描生产工单')
    return
  }
  submitting.value = true
  try {
    await addWorkReport({
      workOrderId: reportForm.workOrderId,
      processId: reportForm.processId,
      workstationId: selectedStationId.value,
      qualifiedQty: reportForm.qualifiedQty,
      unqualifiedQty: reportForm.unqualifiedQty,
      workHours: 0.5,
      operatorName: operatorName.value,
      batchNo: reportForm.batchNo
    })
    if (reportForm.snCode.trim() && activeOrder.value) {
      await addTraceRecord({
        snCode: reportForm.snCode.trim(),
        batchNo: reportForm.batchNo || activeOrder.value.orderNo,
        materialId: activeOrder.value.materialId,
        workOrderId: activeOrder.value.id,
        processId: reportForm.processId,
        workstationId: selectedStationId.value,
        operatorName: operatorName.value,
        qcResult: reportForm.unqualifiedQty > 0 ? 'FAIL' : 'PASS'
      })
    }
    ElMessage.success('报工成功')
    pushLog(
      '报工',
      `${activeOrder.value?.orderNo || ''} 合格 ${reportForm.qualifiedQty} / 不良 ${reportForm.unqualifiedQty}`
    )
    reportForm.snCode = ''
    const oRes = await getWorkOrderList()
    orders.value = oRes.data || []
  } finally {
    submitting.value = false
  }
}

async function triggerAndon(type: 'EQUIPMENT' | 'MATERIAL' | 'QUALITY' | 'PROCESS', label: string) {
  const station = stations.value.find((s) => s.id === selectedStationId.value)
  await addException({
    title: `[安灯呼叫] ${station ? station.stationName + ' - ' : ''}${label}`,
    exceptionType: type,
    severity: 'HIGH',
    workOrderId: reportForm.workOrderId,
    workstationId: selectedStationId.value,
    reporterName: operatorName.value,
    description: `工位终端一键安灯呼叫：${label}`
  })
  ElMessage.warning(`已发送安灯告警：${label}`)
  pushLog('安灯', `${station?.stationName || '当前工位'} · ${label}`)
}

onMounted(async () => {
  const [oRes, pRes, sRes] = await Promise.all([getWorkOrderList(), getProcessList(), getWorkstationList()])
  orders.value = oRes.data || []
  processes.value = pRes.data || []
  stations.value = sRes.data || []
  selectedStationId.value = stations.value[0]?.id
  reportForm.workOrderId = activeOrders.value[0]?.id || orders.value[0]?.id
  reportForm.processId = processes.value[0]?.id
  runPokaYoke()
})
</script>

<style scoped>
.terminal-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.scan-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.card-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.qty-touch-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.submit-big-btn {
  width: 100%;
  height: 50px;
  font-size: 16px;
  font-weight: 600;
}

.andon-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

.andon-btn {
  height: 56px;
  font-size: 15px;
  font-weight: 600;
  margin-left: 0 !important;
}

.sop-body {
  line-height: 1.75;
  color: #303133;
}
</style>
