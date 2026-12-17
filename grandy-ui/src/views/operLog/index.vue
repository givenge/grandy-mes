<template>
  <div class="operlog-management">
    <PageHeading
      title="操作日志"
    />
    <el-card>
      <!-- 搜索表单 -->
      <el-form :model="queryParams" :inline="true" class="search-form">
        <el-form-item label="操作人员">
          <el-input v-model="queryParams.operName" clearable />
        </el-form-item>
        <el-form-item label="操作类型">
          <el-select v-model="queryParams.businessType" clearable>
            <el-option label="其他" :value="0" />
            <el-option label="新增" :value="1" />
            <el-option label="修改" :value="2" />
            <el-option label="删除" :value="3" />
            <el-option label="导出" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery" :icon="Search">搜索</el-button>
          <el-button @click="handleReset" :icon="Refresh">重置</el-button>
        </el-form-item>
      </el-form>

      <!-- 操作日志表格 -->
      <el-table :data="logList" v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="title" label="操作模块" width="150" />
        <el-table-column prop="businessType" label="业务类型" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.businessType === 1" type="primary">新增</el-tag>
            <el-tag v-else-if="row.businessType === 2" type="success">修改</el-tag>
            <el-tag v-else-if="row.businessType === 3" type="danger">删除</el-tag>
            <el-tag v-else-if="row.businessType === 4" type="warning">导出</el-tag>
            <el-tag v-else type="info">其他</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="method" label="请求方法" show-overflow-tooltip />
        <el-table-column prop="requestMethod" label="请求方式" width="100" />
        <el-table-column prop="operName" label="操作人员" width="120" />
        <el-table-column prop="operIp" label="IP地址" width="130" />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 0 ? 'success' : 'danger'">
              {{ row.status === 0 ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operTime" label="操作时间" width="180" />
        <el-table-column v-if="hasPermission('system:operLog:detail')" label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-permission="'system:operLog:detail'" link type="primary" @click="handleDetail(row)" :icon="View">
              详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <el-pagination
        v-model:current-page="queryParams.pageNum"
        v-model:page-size="queryParams.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleQuery"
        @current-change="handleQuery"
        class="pagination"
      />
    </el-card>

    <!-- 详情对话框 -->
    <el-dialog v-model="detailVisible" title="操作日志详情" width="800px">
      <el-descriptions :column="2" border v-if="currentLog">
        <el-descriptions-item label="操作模块">{{ currentLog.title }}</el-descriptions-item>
        <el-descriptions-item label="业务类型">{{ currentLog.businessType }}</el-descriptions-item>
        <el-descriptions-item label="请求方法" :span="2">{{ currentLog.method }}</el-descriptions-item>
        <el-descriptions-item label="请求方式">{{ currentLog.requestMethod }}</el-descriptions-item>
        <el-descriptions-item label="操作人员">{{ currentLog.operName }}</el-descriptions-item>
        <el-descriptions-item label="操作IP">{{ currentLog.operIp }}</el-descriptions-item>
        <el-descriptions-item label="操作地点">{{ currentLog.operLocation }}</el-descriptions-item>
        <el-descriptions-item label="操作时间" :span="2">{{ currentLog.operTime }}</el-descriptions-item>
        <el-descriptions-item label="请求参数" :span="2">
          <pre>{{ currentLog.operParam }}</pre>
        </el-descriptions-item>
        <el-descriptions-item label="返回结果" :span="2">
          <pre>{{ currentLog.jsonResult }}</pre>
        </el-descriptions-item>
        <el-descriptions-item label="错误信息" :span="2" v-if="currentLog.errorMsg">
          <el-text type="danger">{{ currentLog.errorMsg }}</el-text>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { Search, Refresh, View } from '@element-plus/icons-vue'
import PageHeading from '@/components/PageHeading.vue'
import { getOperLogPage, getOperLogById } from '@/api/operLog'
import type { OperLogPageView, OperLogDetailView, OperLogSpecification } from '@/types/operLog'
import type { PageQuery } from '@/types/common'
import { hasPermission } from '@/utils/permission'

const loading = ref(false)
const logList = ref<OperLogPageView[]>([])
const total = ref(0)
const detailVisible = ref(false)
const currentLog = ref<OperLogDetailView>()

const queryParams = reactive<OperLogSpecification & PageQuery>({
  pageNum: 1,
  pageSize: 10,
  operName: '',
  businessType: undefined
})

// 查询操作日志列表
const handleQuery = async () => {
  loading.value = true
  try {
    const res = await getOperLogPage(queryParams)
    logList.value = res.data.rows
    total.value = res.data.totalRowCount
  } catch (error) {
    console.error('查询操作日志失败：', error)
  } finally {
    loading.value = false
  }
}

// 重置搜索
const handleReset = () => {
  queryParams.operName = ''
  queryParams.operatorType = undefined
  queryParams.businessType = undefined
  queryParams.pageNum = 1
  handleQuery()
}

// 查看详情
const handleDetail = async (row: OperLogPageView) => {
  try {
    const res = await getOperLogById(row.id)
    currentLog.value = res.data
    detailVisible.value = true
  } catch (error) {
    console.error('获取详情失败：', error)
  }
}

onMounted(() => {
  handleQuery()
})
</script>

<style scoped>
.operlog-management {
  min-width: 0;
}

.operlog-management pre {
  white-space: pre-wrap;
  word-wrap: break-word;
  margin: 0;
  font-size: 12px;
}
</style>
