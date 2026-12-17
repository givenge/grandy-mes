<template>
  <div class="message-management">
    <PageHeading title="消息通知" />
    <el-card>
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

      <el-table
        :data="messageList"
        v-loading="loading"
        @selection-change="handleSelectionChange"
      >
        <el-table-column v-if="hasPermission('system:message:remove')" type="selection" width="55" />
        <el-table-column prop="type" label="类型" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.type === 'ALARM'" type="danger" size="small">告警</el-tag>
            <el-tag v-else-if="row.type === 'INSPECTION'" type="warning" size="small">巡检简报</el-tag>
            <el-tag v-else-if="row.type === 'SYSTEM'" type="primary" size="small">系统</el-tag>
            <el-tag v-else type="info" size="small">通知</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="220">
          <template #default="{ row }">
            <button
              type="button"
              class="msg-title-btn"
              :class="{ unread: !isMessageRead(row) }"
              @click="openDetail(row)"
            >
              <span v-if="!isMessageRead(row)" class="unread-dot" />
              <span>{{ row.title }}</span>
            </button>
          </template>
        </el-table-column>
        <el-table-column label="摘要" min-width="260">
          <template #default="{ row }">
            <div class="msg-excerpt" @click="openDetail(row)">
              {{ formatExcerpt(row.content) }}
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="isMessageRead(row) ? 'success' : 'warning'" size="small">
              {{ isMessageRead(row) ? '已读' : '未读' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="View" @click="openDetail(row)">查看</el-button>
            <el-button
              v-if="!isMessageRead(row) && hasPermission('system:message:read')"
              link
              type="success"
              @click="handleRead(row)"
              :icon="Check"
            >
              标记已读
            </el-button>
            <el-button
              v-permission="'system:message:remove'"
              link
              type="danger"
              @click="handleDelete(row)"
              :icon="Delete"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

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

    <el-dialog v-model="detailVisible" :title="activeMessage?.title || '消息详情'" width="680px">
      <div v-if="activeMessage" class="detail-body">
        <div class="detail-meta">
          <el-tag v-if="activeMessage.type === 'ALARM'" type="danger" size="small">告警</el-tag>
          <el-tag v-else-if="activeMessage.type === 'INSPECTION'" type="warning" size="small">巡检简报</el-tag>
          <el-tag v-else-if="activeMessage.type === 'SYSTEM'" type="primary" size="small">系统</el-tag>
          <el-tag v-else type="info" size="small">通知</el-tag>
          <el-tag :type="isMessageRead(activeMessage) ? 'success' : 'warning'" size="small">
            {{ isMessageRead(activeMessage) ? '已读' : '未读' }}
          </el-tag>
          <span class="detail-time">{{ activeMessage.createTime }}</span>
        </div>
        <div class="detail-markdown" v-html="renderMarkdown(activeMessage.content)" />
      </div>
      <template #footer>
        <el-button type="primary" @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Check, Delete, View } from '@element-plus/icons-vue'
import PageHeading from '@/components/PageHeading.vue'
import { renderMarkdown } from '@/utils/markdown'
import { getMessagePage, readMessage, readAllMessages, deleteMessage } from '@/api/message'
import type { Message } from '@/types/message'
import type { PageQuery } from '@/types/common'
import { hasPermission } from '@/utils/permission'

const loading = ref(false)
const messageList = ref<Message[]>([])
const total = ref(0)
const selectedIds = ref<number[]>([])
const detailVisible = ref(false)
const activeMessage = ref<Message | null>(null)

const queryParams = reactive<PageQuery>({
  pageNum: 1,
  pageSize: 10
})

function isMessageRead(row: Message): boolean {
  return Boolean(row.read ?? row.isRead)
}

function formatExcerpt(content?: string): string {
  if (!content) return '-'
  const plain = content
    .replace(/^#{1,6}\s+/gm, '')
    .replace(/\*\*(.*?)\*\*/g, '$1')
    .replace(/`([^`]+)`/g, '$1')
    .replace(/[\r\n]+/g, ' ')
    .replace(/\s{2,}/g, ' ')
    .trim()
  return plain.length > 72 ? `${plain.slice(0, 72)}...` : plain
}

function notifyUnreadUpdated() {
  window.dispatchEvent(new CustomEvent('message-unread-updated'))
}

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

const openDetail = async (row: Message) => {
  activeMessage.value = row
  detailVisible.value = true
  if (!isMessageRead(row) && hasPermission('system:message:read')) {
    try {
      await readMessage({ id: row.id })
      row.read = true
      row.isRead = true
      notifyUnreadUpdated()
    } catch (error) {
      console.error('自动标记已读失败：', error)
    }
  }
}

const handleRead = async (row: Message) => {
  try {
    await readMessage({ id: row.id })
    row.read = true
    row.isRead = true
    ElMessage.success('已标记为已读')
    notifyUnreadUpdated()
    handleQuery()
  } catch (error) {
    console.error('标记已读失败：', error)
  }
}

const handleReadAll = async () => {
  try {
    await readAllMessages()
    ElMessage.success('已全部标记为已读')
    notifyUnreadUpdated()
    handleQuery()
  } catch (error) {
    console.error('全部已读失败：', error)
  }
}

const handleDelete = async (row: Message) => {
  try {
    await ElMessageBox.confirm('确定要删除这条消息吗？', '', {
      type: 'warning'
    })
    await deleteMessage([row.id])
    ElMessage.success('删除成功')
    notifyUnreadUpdated()
    handleQuery()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败：', error)
    }
  }
}

const handleBatchDelete = async () => {
  try {
    await ElMessageBox.confirm('确定要删除选中的消息吗？', '', {
      type: 'warning'
    })
    await deleteMessage(selectedIds.value)
    ElMessage.success('删除成功')
    notifyUnreadUpdated()
    handleQuery()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('批量删除失败：', error)
    }
  }
}

const handleSelectionChange = (selection: Message[]) => {
  selectedIds.value = selection.map((item) => item.id)
}

onMounted(() => {
  handleQuery()
})
</script>

<style scoped>
.message-management {
  min-width: 0;
}

.msg-title-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 0;
  border: 0;
  background: transparent;
  color: #303133;
  font-size: 14px;
  text-align: left;
  cursor: pointer;
}

.msg-title-btn.unread {
  font-weight: 600;
  color: #111827;
}

.msg-title-btn:hover {
  color: #2563eb;
}

.unread-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #f59e0b;
  flex-shrink: 0;
}

.msg-excerpt {
  color: #606266;
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  cursor: pointer;
}

.msg-excerpt:hover {
  color: #2563eb;
}

.detail-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-bottom: 12px;
  margin-bottom: 14px;
  border-bottom: 1px solid #ebeef5;
}

.detail-time {
  margin-left: auto;
  font-size: 12px;
  color: #909399;
}

.detail-markdown {
  line-height: 1.75;
  color: #303133;
  max-height: 60vh;
  overflow-y: auto;
}

.detail-markdown :deep(h3),
.detail-markdown :deep(h4) {
  margin: 12px 0 8px;
  color: #111827;
}

.detail-markdown :deep(ul),
.detail-markdown :deep(ol) {
  padding-left: 20px;
  margin: 6px 0;
}

.detail-markdown :deep(code) {
  padding: 2px 6px;
  border-radius: 4px;
  background: #f3f4f6;
  color: #dc2626;
  font-size: 12px;
}
</style>
