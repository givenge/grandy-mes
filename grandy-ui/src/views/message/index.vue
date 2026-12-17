<template>
  <div class="message-management">
    <PageHeading
      title="消息通知"
    />
    <el-card>
      <!-- 操作按钮 -->
      <div v-if="hasPermission(['system:message:read', 'system:message:remove'])" class="toolbar">
        <el-button v-permission="'system:message:read'" type="primary" @click="handleReadAll" :icon="Check">全部已读</el-button>
        <el-button
          v-permission="'system:message:remove'"
          type="danger"
          :disabled="selectedIds.length === 0"
          @click="handleBatchDelete"
          :icon="Delete"
        >
          批量删除
        </el-button>
      </div>

      <!-- 消息列表 -->
      <el-table
        :data="messageList"
        v-loading="loading"
        @selection-change="handleSelectionChange"
      >
        <el-table-column v-if="hasPermission('system:message:remove')" type="selection" width="55" />
        <el-table-column prop="type" label="类型" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.type === 'ALARM'" type="danger">告警</el-tag>
            <el-tag v-else-if="row.type === 'SYSTEM'" type="primary">系统</el-tag>
            <el-tag v-else type="info">通知</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" />
        <el-table-column prop="content" label="内容" show-overflow-tooltip />
        <el-table-column prop="isRead" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.isRead ? 'success' : 'warning'">
              {{ row.isRead ? '已读' : '未读' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column v-if="hasPermission(['system:message:read', 'system:message:remove'])" label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="!row.isRead && hasPermission('system:message:read')"
              link
              type="primary"
              @click="handleRead(row)"
              :icon="Check"
            >
              标记已读
            </el-button>
            <el-button v-permission="'system:message:remove'" link type="danger" @click="handleDelete(row)" :icon="Delete">删除</el-button>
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
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Check, Delete } from '@element-plus/icons-vue'
import PageHeading from '@/components/PageHeading.vue'
import { getMessagePage, readMessage, readAllMessages, deleteMessage } from '@/api/message'
import type { Message } from '@/types/message'
import type { PageQuery } from '@/types/common'
import { hasPermission } from '@/utils/permission'

const loading = ref(false)
const messageList = ref<Message[]>([])
const total = ref(0)
const selectedIds = ref<number[]>([])

const queryParams = reactive<PageQuery>({
  pageNum: 1,
  pageSize: 10
})

// 查询消息列表
const handleQuery = async () => {
  loading.value = true
  try {
    const res = await getMessagePage(queryParams)
    messageList.value = res.data.rows
    total.value = res.data.totalRowCount
  } catch (error) {
    console.error('查询消息失败：', error)
  } finally {
    loading.value = false
  }
}

// 标记已读
const handleRead = async (row: Message) => {
  try {
    await readMessage({ id: row.id })
    ElMessage.success('已标记为已读')
    handleQuery()
  } catch (error) {
    console.error('标记已读失败：', error)
  }
}

// 全部已读
const handleReadAll = async () => {
  try {
    await readAllMessages()
    ElMessage.success('已全部标记为已读')
    handleQuery()
  } catch (error) {
    console.error('全部已读失败：', error)
  }
}

// 删除消息
const handleDelete = async (row: Message) => {
  try {
    await ElMessageBox.confirm('确定要删除这条消息吗？', '', {
      type: 'warning'
    })
    
    await deleteMessage([row.id])
    ElMessage.success('删除成功')
    handleQuery()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败：', error)
    }
  }
}

// 批量删除
const handleBatchDelete = async () => {
  try {
    await ElMessageBox.confirm('确定要删除选中的消息吗？', '', {
      type: 'warning'
    })
    
    await deleteMessage(selectedIds.value)
    ElMessage.success('删除成功')
    handleQuery()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('批量删除失败：', error)
    }
  }
}

// 选择变化
const handleSelectionChange = (selection: Message[]) => {
  selectedIds.value = selection.map(item => item.id)
}

onMounted(() => {
  handleQuery()
})
</script>

<style scoped>
.message-management {
  min-width: 0;
}
</style>
