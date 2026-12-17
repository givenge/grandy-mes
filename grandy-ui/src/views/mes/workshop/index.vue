<template>
  <div>
    <PageHeading title="车间与工位" />
    <el-card>
      <el-tabs v-model="activeTab">
        <el-tab-pane label="生产车间" name="workshop">
          <div style="margin-bottom: 12px">
            <el-button type="primary" @click="openWorkshop()">新增车间</el-button>
          </div>
          <el-table :data="workshops" v-loading="loading">
            <el-table-column prop="workshopCode" label="车间编码" width="150" />
            <el-table-column prop="workshopName" label="车间名称" min-width="160" />
            <el-table-column prop="managerName" label="负责人" width="120" />
            <el-table-column prop="location" label="位置" min-width="160" />
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button link type="primary" @click="openWorkshop(row)">编辑</el-button>
                <el-button link type="danger" @click="removeWorkshop(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="产线工位" name="workstation">
          <div style="margin-bottom: 12px">
            <el-button type="primary" @click="openStation()">新增工位</el-button>
          </div>
          <el-table :data="stations" v-loading="loading">
            <el-table-column prop="stationCode" label="工位编码" width="150" />
            <el-table-column prop="stationName" label="工位名称" min-width="160" />
            <el-table-column prop="workshopName" label="所属车间" width="150" />
            <el-table-column prop="stationType" label="类型" width="120" />
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button link type="primary" @click="openStation(row)">编辑</el-button>
                <el-button link type="danger" @click="removeStation(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="wsDialog" :title="wsForm.id ? '编辑车间' : '新增车间'" width="480px">
      <el-form :model="wsForm" label-width="80px">
        <el-form-item label="编码" required><el-input v-model="wsForm.workshopCode" /></el-form-item>
        <el-form-item label="名称" required><el-input v-model="wsForm.workshopName" /></el-form-item>
        <el-form-item label="负责人"><el-input v-model="wsForm.managerName" /></el-form-item>
        <el-form-item label="位置"><el-input v-model="wsForm.location" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="wsDialog = false">取消</el-button>
        <el-button type="primary" @click="saveWorkshop">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="stDialog" :title="stForm.id ? '编辑工位' : '新增工位'" width="480px">
      <el-form :model="stForm" label-width="80px">
        <el-form-item label="编码" required><el-input v-model="stForm.stationCode" /></el-form-item>
        <el-form-item label="名称" required><el-input v-model="stForm.stationName" /></el-form-item>
        <el-form-item label="所属车间" required>
          <el-select v-model="stForm.workshopId" style="width: 100%">
            <el-option v-for="w in workshops" :key="w.id" :label="w.workshopName" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型"><el-input v-model="stForm.stationType" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="stDialog = false">取消</el-button>
        <el-button type="primary" @click="saveStation">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeading from '@/components/PageHeading.vue'
import {
  getWorkshopList, addWorkshop, updateWorkshop, deleteWorkshop,
  getWorkstationList, addWorkstation, updateWorkstation, deleteWorkstation
} from '@/api/mes'
import type { MesWorkshop, MesWorkstation } from '@/types/mes'

const activeTab = ref('workshop')
const loading = ref(false)
const workshops = ref<MesWorkshop[]>([])
const stations = ref<MesWorkstation[]>([])

const wsDialog = ref(false)
const wsForm = reactive<Record<string, unknown>>({ id: undefined, workshopCode: '', workshopName: '', managerName: '', location: '', status: 1 })

const stDialog = ref(false)
const stForm = reactive<Record<string, unknown>>({ id: undefined, stationCode: '', stationName: '', workshopId: undefined, stationType: '', status: 1 })

async function loadAll() {
  loading.value = true
  try {
    const [wRes, sRes] = await Promise.all([getWorkshopList(), getWorkstationList()])
    workshops.value = wRes.data || []
    stations.value = sRes.data || []
  } finally {
    loading.value = false
  }
}

function openWorkshop(row?: MesWorkshop) {
  Object.assign(wsForm, row || { id: undefined, workshopCode: '', workshopName: '', managerName: '', location: '', status: 1 })
  wsDialog.value = true
}

async function saveWorkshop() {
  if (wsForm.id) await updateWorkshop(wsForm)
  else await addWorkshop(wsForm)
  ElMessage.success('保存成功')
  wsDialog.value = false
  loadAll()
}

async function removeWorkshop(id: number) {
  await ElMessageBox.confirm('确认删除该车间？', '提示', { type: 'warning' })
  await deleteWorkshop([id])
  loadAll()
}

function openStation(row?: MesWorkstation) {
  Object.assign(stForm, row || { id: undefined, stationCode: '', stationName: '', workshopId: workshops.value[0]?.id, stationType: '', status: 1 })
  stDialog.value = true
}

async function saveStation() {
  if (stForm.id) await updateWorkstation(stForm)
  else await addWorkstation(stForm)
  ElMessage.success('保存成功')
  stDialog.value = false
  loadAll()
}

async function removeStation(id: number) {
  await ElMessageBox.confirm('确认删除该工位？', '提示', { type: 'warning' })
  await deleteWorkstation([id])
  loadAll()
}

onMounted(loadAll)
</script>
