<template>
  <div>
    <PageHeading title="设备运维" />
    <el-card>
      <el-tabs v-model="activeTab">
        <el-tab-pane label="设备台账" name="equipment">
          <div style="margin-bottom: 12px">
            <el-button type="primary" @click="openEq()">新增设备</el-button>
          </div>
          <el-table :data="equipments" v-loading="loading">
            <el-table-column prop="equipmentCode" label="设备编码" width="150" />
            <el-table-column prop="equipmentName" label="设备名称" min-width="160" />
            <el-table-column prop="model" label="型号" width="130" />
            <el-table-column prop="stationName" label="工位" width="130" />
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 'FAULT' ? 'danger' : row.status === 'RUNNING' ? 'success' : 'info'">
                  {{ row.status }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="ownerName" label="责任人" width="100" />
            <el-table-column prop="lastInspectionTime" label="最近点检" width="170" />
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button link type="primary" @click="openEq(row)">编辑</el-button>
                <el-button link type="danger" @click="removeEq(row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="点检与报修" name="logs">
          <div style="margin-bottom: 12px">
            <el-button type="primary" @click="openLog()">新增记录</el-button>
          </div>
          <el-table :data="logs" v-loading="loading">
            <el-table-column prop="equipmentName" label="设备" width="150" />
            <el-table-column prop="logType" label="类型" width="100">
              <template #default="{ row }">
                <el-tag :type="row.logType === 'REPAIR' ? 'danger' : 'primary'">
                  {{ row.logType === 'REPAIR' ? '报修' : '点检' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="content" label="内容" min-width="200" />
            <el-table-column prop="result" label="处理结果" min-width="160" />
            <el-table-column prop="status" label="状态" width="90" />
            <el-table-column prop="logTime" label="时间" width="170" />
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="eqDialog" :title="eqForm.id ? '编辑设备' : '新增设备'" width="480px">
      <el-form :model="eqForm" label-width="80px">
        <el-form-item label="编码" required><el-input v-model="eqForm.equipmentCode" /></el-form-item>
        <el-form-item label="名称" required><el-input v-model="eqForm.equipmentName" /></el-form-item>
        <el-form-item label="型号"><el-input v-model="eqForm.model" /></el-form-item>
        <el-form-item label="工位">
          <el-select v-model="eqForm.workstationId" clearable style="width: 100%">
            <el-option v-for="s in stations" :key="s.id" :label="s.stationName" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="eqForm.status" style="width: 100%">
            <el-option label="运行" value="RUNNING" />
            <el-option label="空闲" value="IDLE" />
            <el-option label="维保" value="MAINTENANCE" />
            <el-option label="故障" value="FAULT" />
          </el-select>
        </el-form-item>
        <el-form-item label="责任人"><el-input v-model="eqForm.ownerName" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="eqDialog = false">取消</el-button>
        <el-button type="primary" @click="saveEq">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="logDialog" title="新增点检/报修" width="480px">
      <el-form :model="logForm" label-width="80px">
        <el-form-item label="设备" required>
          <el-select v-model="logForm.equipmentId" filterable style="width: 100%">
            <el-option v-for="e in equipments" :key="e.id" :label="`${e.equipmentCode} ${e.equipmentName}`" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="logForm.logType">
            <el-radio value="INSPECTION">点检</el-radio>
            <el-radio value="REPAIR">报修</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="内容" required><el-input v-model="logForm.content" type="textarea" /></el-form-item>
        <el-form-item label="结果"><el-input v-model="logForm.result" /></el-form-item>
        <el-form-item label="执行人"><el-input v-model="logForm.operatorName" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="logDialog = false">取消</el-button>
        <el-button type="primary" @click="saveLog">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeading from '@/components/PageHeading.vue'
import {
  getEquipmentList, addEquipment, updateEquipment, deleteEquipment,
  getEquipmentLogPage, addEquipmentLog, getWorkstationList
} from '@/api/mes'
import type { MesEquipment, MesEquipmentLog, MesWorkstation } from '@/types/mes'

const activeTab = ref('equipment')
const loading = ref(false)
const equipments = ref<MesEquipment[]>([])
const logs = ref<MesEquipmentLog[]>([])
const stations = ref<MesWorkstation[]>([])

const eqDialog = ref(false)
const eqForm = reactive<Record<string, unknown>>({ id: undefined, equipmentCode: '', equipmentName: '', model: '', workstationId: undefined, status: 'IDLE', ownerName: '' })

const logDialog = ref(false)
const logForm = reactive<Record<string, unknown>>({ equipmentId: undefined, logType: 'INSPECTION', content: '', result: '', operatorName: '' })

async function loadAll() {
  loading.value = true
  try {
    const [eRes, lRes, sRes] = await Promise.all([
      getEquipmentList(),
      getEquipmentLogPage({ pageNum: 1, pageSize: 50 }),
      getWorkstationList()
    ])
    equipments.value = eRes.data || []
    logs.value = lRes.data.rows || []
    stations.value = sRes.data || []
  } finally {
    loading.value = false
  }
}

function openEq(row?: MesEquipment) {
  Object.assign(eqForm, row || { id: undefined, equipmentCode: '', equipmentName: '', model: '', workstationId: undefined, status: 'IDLE', ownerName: '' })
  eqDialog.value = true
}

async function saveEq() {
  if (eqForm.id) await updateEquipment(eqForm)
  else await addEquipment(eqForm)
  ElMessage.success('保存成功')
  eqDialog.value = false
  loadAll()
}

async function removeEq(id: number) {
  await ElMessageBox.confirm('确认删除该设备？', '提示', { type: 'warning' })
  await deleteEquipment([id])
  loadAll()
}

function openLog() {
  Object.assign(logForm, { equipmentId: equipments.value[0]?.id, logType: 'INSPECTION', content: '', result: '', operatorName: '' })
  logDialog.value = true
}

async function saveLog() {
  await addEquipmentLog(logForm)
  ElMessage.success('记录已保存')
  logDialog.value = false
  loadAll()
}

onMounted(loadAll)
</script>
