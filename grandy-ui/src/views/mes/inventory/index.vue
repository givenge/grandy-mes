<template>
  <div>
    <PageHeading title="线边库存" />
    <el-card>
      <div style="margin-bottom: 12px">
        <el-button v-permission="'mes:inventory:txn'" type="primary" @click="openTxn()">领料 / 入库 / 退料</el-button>
      </div>
      <el-tabs v-model="activeTab">
        <el-tab-pane label="当前库存" name="stock">
          <el-table :data="stocks" v-loading="loading">
            <el-table-column prop="materialCode" label="物料编码" width="150" />
            <el-table-column prop="materialName" label="物料名称" min-width="160" />
            <el-table-column prop="location" label="库位" width="120" />
            <el-table-column prop="batchNo" label="批次" width="130" />
            <el-table-column prop="qty" label="当前库存" width="110">
              <template #default="{ row }">
                <el-tag :type="row.safetyStock && row.qty < row.safetyStock ? 'danger' : 'success'">
                  {{ row.qty }} {{ row.unit || '' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="safetyStock" label="安全库存" width="110" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="库存流水" name="txn">
          <el-table :data="txns" v-loading="loading">
            <el-table-column prop="txnNo" label="流水单号" width="180" />
            <el-table-column prop="txnType" label="类型" width="100">
              <template #default="{ row }">{{ txnTypeMap[row.txnType] || row.txnType }}</template>
            </el-table-column>
            <el-table-column prop="materialName" label="物料" min-width="150" />
            <el-table-column prop="orderNo" label="关联工单" width="160" />
            <el-table-column prop="changeQty" label="变动量" width="100" />
            <el-table-column prop="balanceQty" label="结余" width="100" />
            <el-table-column prop="operatorName" label="操作员" width="95" />
            <el-table-column prop="txnTime" label="时间" width="170" />
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="txnDialog" title="库存出入库" width="500px">
      <el-form :model="txnForm" label-width="90px">
        <el-form-item label="类型" required>
          <el-radio-group v-model="txnForm.txnType">
            <el-radio value="INBOUND">入库</el-radio>
            <el-radio value="ISSUE">领料</el-radio>
            <el-radio value="RETURN">退料</el-radio>
            <el-radio value="ADJUST">盘点</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="物料" required>
          <el-select v-model="txnForm.materialId" filterable style="width: 100%">
            <el-option v-for="m in materials" :key="m.id" :label="`${m.materialCode} ${m.materialName}`" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="关联工单">
          <el-select v-model="txnForm.workOrderId" clearable filterable style="width: 100%">
            <el-option v-for="o in orders" :key="o.id" :label="o.orderNo" :value="o.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="库位"><el-input v-model="txnForm.location" /></el-form-item>
        <el-form-item label="批次号"><el-input v-model="txnForm.batchNo" /></el-form-item>
        <el-form-item label="数量" required><el-input-number v-model="txnForm.changeQty" :min="0.01" :precision="2" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="txnForm.remark" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="txnDialog = false">取消</el-button>
        <el-button type="primary" @click="submitTxn">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeading from '@/components/PageHeading.vue'
import { getInventoryPage, getInventoryTxnPage, executeInventoryTxn, getMaterialList, getWorkOrderList } from '@/api/mes'
import type { MesInventory, MesInventoryTxn, MesMaterial, MesWorkOrder } from '@/types/mes'

const txnTypeMap: Record<string, string> = { ISSUE: '领料', RETURN: '退料', INBOUND: '入库', ADJUST: '盘点' }
const activeTab = ref('stock')
const loading = ref(false)
const stocks = ref<MesInventory[]>([])
const txns = ref<MesInventoryTxn[]>([])
const materials = ref<MesMaterial[]>([])
const orders = ref<MesWorkOrder[]>([])
const txnDialog = ref(false)

const txnForm = reactive<Record<string, unknown>>({
  txnType: 'INBOUND', materialId: undefined, workOrderId: undefined, location: 'DEFAULT', batchNo: '', changeQty: 1, remark: ''
})

async function loadAll() {
  loading.value = true
  try {
    const [sRes, tRes, mRes, oRes] = await Promise.all([
      getInventoryPage({ pageNum: 1, pageSize: 100 }),
      getInventoryTxnPage({ pageNum: 1, pageSize: 100 }),
      getMaterialList(),
      getWorkOrderList()
    ])
    stocks.value = sRes.data.rows || []
    txns.value = tRes.data.rows || []
    materials.value = mRes.data || []
    orders.value = oRes.data || []
  } finally {
    loading.value = false
  }
}

function openTxn() {
  Object.assign(txnForm, { txnType: 'INBOUND', materialId: materials.value[0]?.id, workOrderId: undefined, location: 'DEFAULT', batchNo: '', changeQty: 1, remark: '' })
  txnDialog.value = true
}

async function submitTxn() {
  await executeInventoryTxn(txnForm)
  ElMessage.success('操作成功')
  txnDialog.value = false
  loadAll()
}

onMounted(loadAll)
</script>
