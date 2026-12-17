<template>
  <div>
    <PageHeading title="质检记录" />
    <el-card>
      <el-form :model="query" :inline="true">
        <el-form-item label="检验类型">
          <el-select v-model="query.inspectType" clearable style="width: 120px">
            <el-option label="IQC" value="IQC" />
            <el-option label="IPQC" value="IPQC" />
            <el-option label="FQC" value="FQC" />
          </el-select>
        </el-form-item>
        <el-form-item label="判定">
          <el-select v-model="query.result" clearable style="width: 120px">
            <el-option label="合格" value="PASS" />
            <el-option label="不合格" value="FAIL" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">搜索</el-button>
          <el-button v-permission="'mes:quality:add'" type="primary" plain @click="openDialog()">新增质检</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="recordNo" label="质检单号" width="180" />
        <el-table-column prop="orderNo" label="工单编号" width="180" />
        <el-table-column prop="inspectType" label="类型" width="90" />
        <el-table-column prop="sampleQty" label="抽检数" width="90" />
        <el-table-column prop="qualifiedQty" label="合格数" width="90" />
        <el-table-column prop="unqualifiedQty" label="不良数" width="90" />
        <el-table-column prop="result" label="判定" width="90">
          <template #default="{ row }">
            <el-tag :type="row.result === 'PASS' ? 'success' : 'danger'">{{ row.result === 'PASS' ? '合格' : '不合格' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="defectReason" label="不良原因" min-width="140" />
        <el-table-column prop="inspectTime" label="检验时间" width="170" />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.result === 'FAIL'" v-permission="'mes:rework:add'" link type="warning" @click="handleCreateRework(row.id)">
              发起返工
            </el-button>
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

    <el-dialog v-model="dialogVisible" title="新增质检记录" width="680px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="生产工单" required>
          <el-select v-model="form.workOrderId" filterable style="width: 100%" @change="loadMatchedTemplate">
            <el-option v-for="o in orders" :key="o.id" :label="`${o.orderNo} (${o.materialName || ''})`" :value="o.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="检验类型">
          <el-select v-model="form.inspectType" style="width: 100%" @change="loadMatchedTemplate">
            <el-option label="IQC 来料" value="IQC" />
            <el-option label="IPQC 过程" value="IPQC" />
            <el-option label="FQC 成品" value="FQC" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="matchedTemplate" label="检验方案">
          <div style="width: 100%">
            <el-tag type="primary" effect="plain" style="margin-bottom: 6px">
              {{ matchedTemplate.templateCode }} · {{ matchedTemplate.templateName }}
            </el-tag>
            <el-table :data="templateItems" size="small" border>
              <el-table-column prop="itemName" label="检验项" min-width="120" />
              <el-table-column prop="standardValue" label="标准要求" width="105" />
              <el-table-column label="公差范围" width="130">
                <template #default="{ row }">
                  {{ row.lowerLimit ?? '-' }} ~ {{ row.upperLimit ?? '-' }} {{ row.unit || '' }}
                </template>
              </el-table-column>
              <el-table-column label="实测值" width="110">
                <template #default="{ row }">
                  <el-input-number v-model="row.measuredValue" :controls="false" :precision="3" size="small" style="width: 100%" @change="evaluateTolerance" />
                </template>
              </el-table-column>
              <el-table-column label="判定" width="68">
                <template #default="{ row }">
                  <el-tag v-if="row.measuredValue !== null && row.measuredValue !== undefined" size="small" :type="isItemOk(row) ? 'success' : 'danger'">
                    {{ isItemOk(row) ? '合格' : '超差' }}
                  </el-tag>
                  <span v-else>-</span>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-form-item>
        <el-form-item label="抽检数量"><el-input-number v-model="form.sampleQty" :min="0" /></el-form-item>
        <el-form-item label="合格数量"><el-input-number v-model="form.qualifiedQty" :min="0" /></el-form-item>
        <el-form-item label="不良数量"><el-input-number v-model="form.unqualifiedQty" :min="0" /></el-form-item>
        <el-form-item label="判定结果">
          <el-radio-group v-model="form.result">
            <el-radio value="PASS">合格</el-radio>
            <el-radio value="FAIL">不合格</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="标准缺陷">
          <el-select v-model="selectedDefectId" clearable filterable placeholder="可选标准缺陷自动带出原因与处置" style="width: 100%" @change="onDefectSelect">
            <el-option v-for="d in defectCodes" :key="d.id" :label="`${d.defectCode} ${d.defectName}`" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="不良原因"><el-input v-model="form.defectReason" /></el-form-item>
        <el-form-item label="处置措施"><el-input v-model="form.disposition" /></el-form-item>
        <el-form-item label="质检员"><el-input v-model="form.inspectorName" disabled /></el-form-item>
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
import { ElMessage } from 'element-plus'
import PageHeading from '@/components/PageHeading.vue'
import { useUserStore } from '@/store/modules/user'
import {
  getQualityPage,
  addQuality,
  getWorkOrderList,
  getDefectCodeList,
  matchInspectTemplate,
  createReworkFromQuality
} from '@/api/mes'
import type { MesDefectCode, MesInspectTemplate, MesInspectTemplateItem, MesQualityRecord, MesWorkOrder } from '@/types/mes'

const userStore = useUserStore()
const loading = ref(false)
const rows = ref<MesQualityRecord[]>([])
const total = ref(0)
const orders = ref<MesWorkOrder[]>([])
const defectCodes = ref<MesDefectCode[]>([])
const selectedDefectId = ref<number | undefined>(undefined)
const matchedTemplate = ref<MesInspectTemplate | null>(null)
const templateItems = ref<MesInspectTemplateItem[]>([])
const dialogVisible = ref(false)

const query = reactive({ inspectType: '', result: '', pageNum: 1, pageSize: 10 })
const form = reactive<Record<string, unknown>>({
  workOrderId: undefined, inspectType: 'IPQC', sampleQty: 10, qualifiedQty: 10, unqualifiedQty: 0, result: 'PASS', defectReason: '', disposition: '', inspectorName: ''
})

async function loadData() {
  loading.value = true
  try {
    const res = await getQualityPage(query)
    rows.value = res.data.rows
    total.value = res.data.totalRowCount
  } finally {
    loading.value = false
  }
}

function openDialog() {
  selectedDefectId.value = undefined
  Object.assign(form, {
    workOrderId: orders.value[0]?.id,
    inspectType: 'IPQC',
    sampleQty: 10,
    qualifiedQty: 10,
    unqualifiedQty: 0,
    result: 'PASS',
    defectReason: '',
    disposition: '',
    inspectorName: userStore.userInfo?.nickName || userStore.userInfo?.userName || ''
  })
  dialogVisible.value = true
  loadMatchedTemplate()
}

async function loadMatchedTemplate() {
  const order = orders.value.find((o) => o.id === form.workOrderId)
  const res = await matchInspectTemplate(order?.materialId, String(form.inspectType || 'IPQC'))
  matchedTemplate.value = res.data || null
  templateItems.value = (res.data?.items || []).map((i) => ({ ...i, measuredValue: null }))
}

function isItemOk(item: MesInspectTemplateItem): boolean {
  if (item.measuredValue === null || item.measuredValue === undefined) return true
  if (item.lowerLimit !== null && item.lowerLimit !== undefined && item.measuredValue < item.lowerLimit) return false
  if (item.upperLimit !== null && item.upperLimit !== undefined && item.measuredValue > item.upperLimit) return false
  return true
}

function evaluateTolerance() {
  const failed = templateItems.value.filter((i) => i.measuredValue !== null && i.measuredValue !== undefined && !isItemOk(i))
  if (failed.length > 0) {
    form.result = 'FAIL'
    if (!form.defectReason) {
      form.defectReason = failed.map((f) => `${f.itemName}超差(${f.measuredValue}${f.unit || ''})`).join('；')
    }
  }
}

async function handleCreateRework(qualityRecordId: number) {
  await createReworkFromQuality(qualityRecordId)
  ElMessage.success('已生成返工/CAPA 单，可在「返工与CAPA」查看')
}

function onDefectSelect(id?: number) {
  if (!id) return
  const d = defectCodes.value.find((item) => item.id === id)
  if (!d) return
  form.defectReason = `${d.defectCode} ${d.defectName}`
  if (d.solution) form.disposition = d.solution
  form.result = 'FAIL'
}

async function submitForm() {
  await addQuality(form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadData()
}

onMounted(async () => {
  const [oRes, dRes] = await Promise.all([getWorkOrderList(), getDefectCodeList({ status: 1 })])
  orders.value = oRes.data || []
  defectCodes.value = dRes.data || []
  loadData()
})
</script>
