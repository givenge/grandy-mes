<template>
  <div>
    <PageHeading title="工序报工" />
    <el-card>
      <el-form :model="query" :inline="true">
        <el-form-item label="报工单号">
          <el-input v-model="query.reportNo" clearable />
        </el-form-item>
        <el-form-item label="批次号">
          <el-input v-model="query.batchNo" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">搜索</el-button>
          <el-button v-permission="'mes:workReport:add'" type="primary" plain @click="openDialog()">新增报工</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="reportNo" label="报工单号" width="180" />
        <el-table-column prop="orderNo" label="工单编号" width="180" />
        <el-table-column prop="processName" label="工序" width="120" />
        <el-table-column prop="stationName" label="工位" width="120" />
        <el-table-column prop="qualifiedQty" label="合格数" width="90" />
        <el-table-column prop="unqualifiedQty" label="不良数" width="90" />
        <el-table-column prop="workHours" label="工时(h)" width="90" />
        <el-table-column prop="operatorName" label="操作员" width="100" />
        <el-table-column prop="reportTime" label="报工时间" width="170" />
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

    <el-dialog v-model="dialogVisible" title="新增报工" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="生产工单" required>
          <el-select v-model="form.workOrderId" filterable style="width: 100%" @change="runPokaYoke">
            <el-option v-for="o in orders" :key="o.id" :label="`${o.orderNo} (${o.materialName || ''})`" :value="o.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="工序">
          <div style="display: flex; gap: 8px; width: 100%">
            <el-select v-model="form.processId" clearable style="flex: 1" @change="runPokaYoke">
              <el-option v-for="p in processes" :key="p.id" :label="p.processName" :value="p.id" />
            </el-select>
            <el-button
              v-if="pokaCheck && (pokaCheck.sopTitle || pokaCheck.sopContent || pokaCheck.sopUrl)"
              type="info"
              plain
              @click="sopDialog = true"
            >
              查看 SOP
            </el-button>
          </div>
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
          title="当前工序为工艺必检点，报工后请及时录入质检记录"
          type="warning"
          show-icon
          :closable="false"
          style="margin-bottom: 14px"
        />
        <el-form-item label="工位">
          <el-select v-model="form.workstationId" clearable style="width: 100%">
            <el-option v-for="s in stations" :key="s.id" :label="s.stationName" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="合格数量" required>
          <el-input-number v-model="form.qualifiedQty" :min="0" :precision="2" />
        </el-form-item>
        <el-form-item label="不良数量">
          <el-input-number v-model="form.unqualifiedQty" :min="0" :precision="2" />
        </el-form-item>
        <el-form-item label="工时(h)">
          <el-input-number v-model="form.workHours" :min="0" :precision="2" />
        </el-form-item>
        <el-form-item label="操作员">
          <el-input v-model="form.operatorName" disabled />
        </el-form-item>
        <el-form-item label="批次号">
          <el-input v-model="form.batchNo" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :disabled="pokaCheck !== null && !pokaCheck.allowed" @click="submitForm">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="sopDialog" :title="pokaCheck?.sopTitle || '电子作业指导书 (SOP)'" width="600px">
      <div v-if="pokaCheck?.sopUrl" style="margin-bottom: 12px">
        <el-link :href="pokaCheck.sopUrl" target="_blank" type="primary">打开 SOP 附件链接</el-link>
      </div>
      <div style="line-height: 1.7" v-html="renderMarkdown(pokaCheck?.sopContent || '暂无 SOP 正文')"></div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeading from '@/components/PageHeading.vue'
import { useUserStore } from '@/store/modules/user'
import { renderMarkdown } from '@/utils/markdown'
import {
  getWorkReportPage,
  addWorkReport,
  checkWorkReportPokaYoke,
  getWorkOrderList,
  getProcessList,
  getWorkstationList
} from '@/api/mes'
import type { MesProcess, MesWorkOrder, MesWorkReport, MesWorkstation, PokaYokeCheckResult } from '@/types/mes'

const userStore = useUserStore()
const loading = ref(false)
const rows = ref<MesWorkReport[]>([])
const total = ref(0)
const orders = ref<MesWorkOrder[]>([])
const processes = ref<MesProcess[]>([])
const stations = ref<MesWorkstation[]>([])
const dialogVisible = ref(false)
const sopDialog = ref(false)
const pokaCheck = ref<PokaYokeCheckResult | null>(null)

async function runPokaYoke() {
  if (!form.processId) {
    pokaCheck.value = null
    return
  }
  const res = await checkWorkReportPokaYoke(form.workOrderId as number | undefined, form.processId as number)
  pokaCheck.value = res.data
}

const query = reactive({ reportNo: '', batchNo: '', pageNum: 1, pageSize: 10 })
const form = reactive<Record<string, unknown>>({
  workOrderId: undefined, processId: undefined, workstationId: undefined, qualifiedQty: 0, unqualifiedQty: 0, workHours: 0, operatorName: '', batchNo: ''
})

async function loadData() {
  loading.value = true
  try {
    const res = await getWorkReportPage(query)
    rows.value = res.data.rows
    total.value = res.data.totalRowCount
  } finally {
    loading.value = false
  }
}

function openDialog() {
  Object.assign(form, {
    workOrderId: orders.value[0]?.id,
    processId: undefined,
    workstationId: undefined,
    qualifiedQty: 0,
    unqualifiedQty: 0,
    workHours: 0,
    operatorName: userStore.userInfo?.nickName || userStore.userInfo?.userName || '',
    batchNo: ''
  })
  pokaCheck.value = null
  dialogVisible.value = true
}

async function submitForm() {
  await addWorkReport(form)
  ElMessage.success('报工已提交')
  dialogVisible.value = false
  loadData()
}

onMounted(async () => {
  const [oRes, pRes, sRes] = await Promise.all([getWorkOrderList(), getProcessList(), getWorkstationList()])
  orders.value = oRes.data || []
  processes.value = pRes.data || []
  stations.value = sRes.data || []
  loadData()
})
</script>
