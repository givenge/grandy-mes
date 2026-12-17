<template>
  <div class="online-user">
    <PageHeading title="在线用户">
      <el-button type="primary" @click="handleRefresh" :icon="Refresh">刷新</el-button>
    </PageHeading>
    <el-card>
      <el-table :data="onlineUsers" v-loading="loading">
        <el-table-column prop="id" label="用户ID" width="100" />
        <el-table-column prop="userName" label="用户名" />
        <el-table-column v-if="hasPermission('system:user:kickout')" label="操作" width="150">
          <template #default="{ row }">
            <el-button v-permission="'system:user:kickout'" link type="danger" @click="handleKickOut(row)" :icon="Close">
              踢出
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Close } from '@element-plus/icons-vue'
import PageHeading from '@/components/PageHeading.vue'
import { getOnlineUsers, kickOut } from '@/api/user'
import type { OnlineUser } from '@/types/user'
import { hasPermission } from '@/utils/permission'

const loading = ref(false)
const onlineUsers = ref<OnlineUser[]>([])

// 获取在线用户列表
const fetchOnlineUsers = async () => {
  loading.value = true
  try {
    const res = await getOnlineUsers()
    onlineUsers.value = res.data
  } catch (error) {
    console.error('获取在线用户失败：', error)
  } finally {
    loading.value = false
  }
}

// 刷新列表
const handleRefresh = () => {
  fetchOnlineUsers()
}

// 踢出用户
const handleKickOut = async (row: OnlineUser) => {
  try {
    await ElMessageBox.confirm(
      `确定要踢出用户 ${row.userName} 吗？`,
      '',
      { type: 'warning' }
    )
    
    await kickOut(row.id)
    ElMessage.success('踢出成功')
    fetchOnlineUsers()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('踢出用户失败：', error)
    }
  }
}

onMounted(() => {
  fetchOnlineUsers()
})
</script>

<style scoped>
.online-user {
  min-width: 0;
}

</style>
