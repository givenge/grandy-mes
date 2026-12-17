<template>
  <div>
    <PageHeading title="工序与工艺路线" />
    <el-card>
      <el-tabs v-model="activeTab">
        <el-tab-pane label="工艺路线" name="route">
          <div style="margin-bottom: 12px">
            <el-button type="primary" @click="openRoute()">新增路线</el-button>
          </div>
          <el-table :data="routes" v-loading="loading">
            <el-table-column prop="routeCode" label="路线编码" width="150" />
            <el-table-column prop="routeName" label="路线名称" min-width="160" />
            <el-table-column prop="materialName" label="产品物料" min-width="160" />
            <el-table-column prop="version" label="版本" width="90" />
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button link type="primary" @click="openRoute(row.id)">编辑</el-button>
                <el-button link type="danger" @click="removeRoute(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="标准工序" name="process">
          <div style="margin-bottom: 12px">
            <el-button type="primary" @click="openProcess()">新增工序</el-button>
          </div>
          <el-table :data="processes" v-loading="loading">
            <el-table-column prop="processCode" label="工序编码" width="150" />
            <el-table-column prop="processName" label="工序名称" min-width="160" />
            <el-table-column prop="processType" label="类型" width="120" />
            <el-table-column prop="standardTime" label="标准工时(分)" width="130" />
            <el-table-column label="电子 SOP" min-width="180">
              <template #default="{ row }">
                <el-button v-if="row.sopTitle || row.sopContent || row.sopUrl" link type="primary" @click="openSop(row)">
                  {{ row.sopTitle || '查看 SOP' }}
                </el-button>
                <span v-else style="color: #909399">-</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button link type="primary" @click="openProcess(row)">编辑</el-button>
                <el-button link type="danger" @click="removeProcess(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="pDialog" :title="pForm.id ? '编辑工序' : '新增工序'" width="580px">
      <el-form :model="pForm" label-width="95px">
        <el-form-item label="工序编码" required><el-input v-model="pForm.processCode" /></el-form-item>
        <el-form-item label="工序名称" required><el-input v-model="pForm.processName" /></el-form-item>
        <el-form-item label="类型"><el-input v-model="pForm.processType" /></el-form-item>
        <el-form-item label="标准工时"><el-input-number v-model="pForm.standardTime" :min="0" :precision="2" /></el-form-item>
        <el-form-item label="SOP 标题"><el-input v-model="pForm.sopTitle" /></el-form-item>
        <el-form-item label="SOP 附件">
          <div style="display: flex; gap: 8px; width: 100%">
            <el-input v-model="pForm.sopUrl" placeholder="PDF / 图片链接或直接上传" style="flex: 1" />
            <el-button :loading="uploadingSop" @click="triggerSopUpload">上传文件</el-button>
            <input ref="sopFileRef" type="file" accept=".pdf,.png,.jpg,.jpeg,.webp,.svg" style="display: none" @change="handleSopFile" />
          </div>
        </el-form-item>
        <el-form-item label="SOP 正文">
          <el-input v-model="pForm.sopContent" type="textarea" :rows="5" placeholder="支持 Markdown" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pDialog = false">取消</el-button>
        <el-button type="primary" @click="saveProcess">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="sopDialog" :title="activeSop.title || '电子作业指导书 (SOP)'" width="600px">
      <div v-if="activeSop.url" style="margin-bottom: 12px">
        <el-link :href="activeSop.url" target="_blank" type="primary">打开 SOP 附件链接</el-link>
      </div>
      <div style="line-height: 1.7" v-html="renderMarkdown(activeSop.content || '暂无 SOP 正文')"></div>
    </el-dialog>

    <el-dialog v-model="rDialog" :title="rForm.id ? '编辑工艺路线' : '新增工艺路线'" width="720px">
      <el-form :model="rForm" label-width="90px">
        <el-form-item label="路线编码" required><el-input v-model="rForm.routeCode" /></el-form-item>
        <el-form-item label="路线名称" required><el-input v-model="rForm.routeName" /></el-form-item>
        <el-form-item label="产品物料" required>
          <el-select v-model="rForm.materialId" filterable style="width: 100%">
            <el-option v-for="m in materials" :key="m.id" :label="`${m.materialCode} ${m.materialName}`" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="工序步骤">
          <div style="width: 100%">
            <el-button size="small" type="primary" plain @click="addStep" style="margin-bottom: 8px">添加步骤</el-button>
            <el-table :data="rForm.steps" size="small" border>
              <el-table-column label="顺序" width="90">
                <template #default="{ row }"><el-input-number v-model="row.stepOrder" :min="1" size="small" style="width: 100%" /></template>
              </el-table-column>
              <el-table-column label="工序" min-width="180">
                <template #default="{ row }">
                  <el-select v-model="row.processId" filterable style="width: 100%">
                    <el-option v-for="p in processes" :key="p.id" :label="p.processName" :value="p.id" />
                  </el-select>
                </template>
              </el-table-column>
              <el-table-column label="工时(分)" width="110">
                <template #default="{ row }"><el-input-number v-model="row.standardTime" :min="0" size="small" style="width: 100%" /></template>
              </el-table-column>
              <el-table-column label="质检点" width="80">
                <template #default="{ row }"><el-switch v-model="row.checkPoint" :active-value="1" :inactive-value="0" /></template>
              </el-table-column>
              <el-table-column width="60">
                <template #default="{ $index }"><el-button link type="danger" @click="rForm.steps.splice($index, 1)">删</el-button></template>
              </el-table-column>
            </el-table>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rDialog = false">取消</el-button>
        <el-button type="primary" @click="saveRoute">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeading from '@/components/PageHeading.vue'
import { renderMarkdown } from '@/utils/markdown'
import {
  getProcessList, addProcess, updateProcess, deleteProcess,
  getRouteList, getRouteDetail, addRoute, updateRoute, deleteRoute, getMaterialList, uploadMesFile
} from '@/api/mes'
import type { MesMaterial, MesProcess, MesRoute, MesRouteStep } from '@/types/mes'

const activeTab = ref('route')
const loading = ref(false)
const materials = ref<MesMaterial[]>([])
const processes = ref<MesProcess[]>([])
const routes = ref<MesRoute[]>([])

const pDialog = ref(false)
const pForm = reactive<Record<string, unknown>>({
  id: undefined,
  processCode: '',
  processName: '',
  processType: '',
  standardTime: 0,
  sopTitle: '',
  sopUrl: '',
  sopContent: '',
  status: 1
})

const sopDialog = ref(false)
const activeSop = reactive({ title: '', url: '', content: '' })
const uploadingSop = ref(false)
const sopFileRef = ref<HTMLInputElement | null>(null)

function triggerSopUpload() {
  sopFileRef.value?.click()
}

async function handleSopFile(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  uploadingSop.value = true
  try {
    const res = await uploadMesFile(file)
    pForm.sopUrl = res.data.url
    if (!pForm.sopTitle) pForm.sopTitle = res.data.fileName
    ElMessage.success('SOP 附件上传成功')
  } finally {
    uploadingSop.value = false
    input.value = ''
  }
}

function openSop(row: MesProcess) {
  activeSop.title = row.sopTitle || `${row.processName} 作业指导书`
  activeSop.url = row.sopUrl || ''
  activeSop.content = row.sopContent || ''
  sopDialog.value = true
}

const rDialog = ref(false)
const rForm = reactive<{ id?: number; routeCode: string; routeName: string; materialId?: number; version: string; defaultFlag: number; status: number; steps: MesRouteStep[] }>({
  routeCode: '', routeName: '', version: 'V1', defaultFlag: 1, status: 1, steps: []
})

async function loadAll() {
  loading.value = true
  try {
    const [mRes, pRes, rRes] = await Promise.all([getMaterialList(), getProcessList(), getRouteList()])
    materials.value = mRes.data || []
    processes.value = pRes.data || []
    routes.value = rRes.data || []
  } finally {
    loading.value = false
  }
}

function openProcess(row?: MesProcess) {
  Object.assign(
    pForm,
    row || {
      id: undefined,
      processCode: '',
      processName: '',
      processType: '',
      standardTime: 0,
      sopTitle: '',
      sopUrl: '',
      sopContent: '',
      status: 1
    }
  )
  pDialog.value = true
}

async function saveProcess() {
  if (pForm.id) await updateProcess(pForm)
  else await addProcess(pForm)
  ElMessage.success('保存成功')
  pDialog.value = false
  loadAll()
}

async function removeProcess(id: number) {
  await ElMessageBox.confirm('确认删除该工序？', '提示', { type: 'warning' })
  await deleteProcess([id])
  loadAll()
}

async function openRoute(id?: number) {
  if (id) {
    const res = await getRouteDetail(id)
    Object.assign(rForm, { ...res.data, steps: (res.data.steps || []).map((s) => ({ ...s })) })
  } else {
    Object.assign(rForm, { id: undefined, routeCode: '', routeName: '', materialId: materials.value[0]?.id, version: 'V1', defaultFlag: 1, status: 1, steps: [] })
  }
  rDialog.value = true
}

function addStep() {
  rForm.steps.push({ processId: processes.value[0]?.id || 0, stepOrder: rForm.steps.length + 1, standardTime: 0, checkPoint: 0 })
}

async function saveRoute() {
  if (rForm.id) await updateRoute(rForm)
  else await addRoute(rForm)
  ElMessage.success('保存成功')
  rDialog.value = false
  loadAll()
}

async function removeRoute(id: number) {
  await ElMessageBox.confirm('确认删除该工艺路线？', '提示', { type: 'warning' })
  await deleteRoute([id])
  loadAll()
}

onMounted(loadAll)
</script>
