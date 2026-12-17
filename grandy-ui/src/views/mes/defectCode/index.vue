<template>
  <div class="defect-page">
    <PageHeading title="缺陷代码库" />

    <el-card shadow="never" class="pareto-card">
      <div class="card-head">
        <span>不良原因柏拉图</span>
        <el-tag size="small" type="info" effect="plain">
          不合格记录 {{ pareto?.totalFailRecords ?? 0 }} · 不良总数 {{ pareto?.totalDefectQty ?? 0 }}
        </el-tag>
      </div>
      <div v-if="pareto && pareto.items.length" ref="paretoRef" class="pareto-chart" />
      <el-empty v-else description="暂无不合格统计数据" :image-size="56" />
    </el-card>

    <el-card shadow="never">
      <el-form :model="query" :inline="true">
        <el-form-item label="编码">
          <el-input v-model="query.defectCode" clearable />
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model="query.defectName" clearable />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="query.category" clearable style="width: 120px">
            <el-option v-for="(label, val) in categoryMap" :key="val" :label="label" :value="val" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">搜索</el-button>
          <el-button @click="resetQuery">重置</el-button>
          <el-button type="primary" plain @click="openDialog()">新增缺陷代码</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="defectCode" label="缺陷编码" width="150" />
        <el-table-column prop="defectName" label="缺陷名称" min-width="180" />
        <el-table-column prop="category" label="分类" width="100">
          <template #default="{ row }">
            <el-tag effect="plain">{{ categoryMap[row.category] || row.category }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="severity" label="默认等级" width="100">
          <template #default="{ row }">
            <el-tag :type="row.severity === 'CRITICAL' || row.severity === 'HIGH' ? 'danger' : row.severity === 'MEDIUM' ? 'warning' : 'info'">
              {{ row.severity }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="solution" label="标准处置建议" min-width="220" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="84">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row.id)">删除</el-button>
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑缺陷代码' : '新增缺陷代码'" width="520px">
      <el-form :model="form" label-width="96px">
        <el-form-item label="缺陷编码" required>
          <el-input v-model="form.defectCode" />
        </el-form-item>
        <el-form-item label="缺陷名称" required>
          <el-input v-model="form.defectName" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.category" style="width: 100%">
            <el-option v-for="(label, val) in categoryMap" :key="val" :label="label" :value="val" />
          </el-select>
        </el-form-item>
        <el-form-item label="默认等级">
          <el-select v-model="form.severity" style="width: 100%">
            <el-option label="低" value="LOW" />
            <el-option label="中" value="MEDIUM" />
            <el-option label="高" value="HIGH" />
            <el-option label="紧急" value="CRITICAL" />
          </el-select>
        </el-form-item>
        <el-form-item label="处置建议">
          <el-input v-model="form.solution" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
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
import { ref, reactive, nextTick, onMounted, onUnmounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as echarts from 'echarts/core'
import { BarChart, LineChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import PageHeading from '@/components/PageHeading.vue'
import {
  getDefectCodePage,
  getDefectPareto,
  addDefectCode,
  updateDefectCode,
  deleteDefectCode
} from '@/api/mes'
import type { DefectParetoResult, MesDefectCode } from '@/types/mes'

echarts.use([BarChart, LineChart, GridComponent, TooltipComponent, LegendComponent, CanvasRenderer])

const categoryMap: Record<string, string> = {
  APPEARANCE: '外观',
  FUNCTION: '功能',
  DIMENSION: '尺寸',
  MATERIAL: '来料',
  ASSEMBLY: '装配',
  OTHER: '其它'
}

const loading = ref(false)
const rows = ref<MesDefectCode[]>([])
const total = ref(0)
const pareto = ref<DefectParetoResult | null>(null)
const paretoRef = ref<HTMLElement | null>(null)
let chart: echarts.ECharts | null = null

const dialogVisible = ref(false)
const query = reactive({ defectCode: '', defectName: '', category: '', pageNum: 1, pageSize: 10 })
const form = reactive<Record<string, unknown>>({
  id: undefined, defectCode: '', defectName: '', category: 'OTHER', severity: 'MEDIUM', solution: '', status: 1, remark: ''
})

async function loadData() {
  loading.value = true
  try {
    const res = await getDefectCodePage(query)
    rows.value = res.data.rows
    total.value = res.data.totalRowCount
  } finally {
    loading.value = false
  }
}

async function loadPareto() {
  const res = await getDefectPareto(10)
  pareto.value = res.data
  await nextTick()
  if (chart) {
    chart.dispose()
    chart = null
  }
  if (!paretoRef.value || !pareto.value?.items.length) return
  chart = echarts.init(paretoRef.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { top: 0, left: 'center', itemWidth: 10, itemHeight: 10 },
    grid: { left: 12, right: 16, top: 44, bottom: 8, containLabel: true },
    xAxis: { type: 'category', data: pareto.value.items.map((i) => i.defect) },
    yAxis: [
      { type: 'value', name: '不良数', splitLine: { lineStyle: { color: '#f1f5f9' } } },
      { type: 'value', name: '累计%', min: 0, max: 100, splitLine: { show: false } }
    ],
    series: [
      { name: '不良数', type: 'bar', barMaxWidth: 34, itemStyle: { color: '#ef4444', borderRadius: [4, 4, 0, 0] }, data: pareto.value.items.map((i) => i.qty) },
      { name: '累计占比(%)', type: 'line', yAxisIndex: 1, smooth: true, itemStyle: { color: '#2563eb' }, data: pareto.value.items.map((i) => i.cumulativePercent) }
    ]
  })
}

function resetQuery() {
  query.defectCode = ''
  query.defectName = ''
  query.category = ''
  query.pageNum = 1
  loadData()
}

function openDialog(row?: MesDefectCode) {
  Object.assign(form, row || {
    id: undefined, defectCode: '', defectName: '', category: 'OTHER', severity: 'MEDIUM', solution: '', status: 1, remark: ''
  })
  dialogVisible.value = true
}

async function submitForm() {
  if (form.id) await updateDefectCode(form)
  else await addDefectCode(form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadData()
  loadPareto()
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('确认删除该缺陷代码？', '提示', { type: 'warning' })
  await deleteDefectCode([id])
  ElMessage.success('删除成功')
  loadData()
}

function handleResize() {
  chart?.resize()
}

onMounted(() => {
  loadData()
  loadPareto()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
})
</script>

<style scoped>
.defect-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 10px;
}

.pareto-chart {
  width: 100%;
  height: 220px;
}
</style>
