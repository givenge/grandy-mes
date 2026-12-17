<template>
  <div class="user-management">
    <PageHeading
      title="用户管理"
    />
    <el-card>
      <!-- 搜索表单 -->
      <el-form :model="queryParams" :inline="true" class="search-form">
        <el-form-item label="用户名">
          <el-input v-model="queryParams.userName" clearable />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="queryParams.nickName" clearable />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="queryParams.phone" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery" :icon="Search">搜索</el-button>
          <el-button @click="handleReset" :icon="Refresh">重置</el-button>
        </el-form-item>
      </el-form>

      <!-- 操作按钮 -->
      <div v-if="hasPermission(['system:user:add', 'system:user:export'])" class="toolbar">
        <el-button v-permission="'system:user:add'" type="primary" @click="handleAdd" :icon="Plus">新增用户</el-button>
        <el-button v-permission="'system:user:export'" type="success" @click="handleExport" :icon="Download">导出</el-button>
      </div>

      <!-- 用户表格 -->
      <el-table :data="userList" v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="userName" label="用户名" width="120" />
        <el-table-column prop="nickName" label="昵称" width="120" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column prop="sex" label="性别" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.sex === 1" type="primary">男</el-tag>
            <el-tag v-else-if="row.sex === 0" type="danger">女</el-tag>
            <el-tag v-else type="info">未知</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="roles" label="角色">
          <template #default="{ row }">
            <el-tag v-for="role in row.roles" :key="role.id" class="role-tag">
              {{ role.roleName }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column v-if="hasPermission(['system:user:edit', 'system:user:resetPwd'])" label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button v-permission="'system:user:edit'" link type="primary" @click="handleEdit(row)" :icon="Edit">编辑</el-button>
            <el-button v-permission="'system:user:resetPwd'" link type="primary" @click="handlePasswordChange(row)">修改密码</el-button>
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

    <!-- 用户表单对话框 -->
    <UserForm
      v-model:visible="dialogVisible"
      :user-id="currentUserId"
      @success="handleQuery"
    />
    <UserPasswordForm
      v-model:visible="passwordDialogVisible"
      :user-id="passwordUserId"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Refresh, Plus, Download, Edit } from '@element-plus/icons-vue'
import PageHeading from '@/components/PageHeading.vue'
import { getUserPage, exportUser } from '@/api/user'
import type { UserView, UserSpecification } from '@/types/user'
import type { PageQuery } from '@/types/common'
import UserForm from './components/UserForm.vue'
import UserPasswordForm from './components/UserPasswordForm.vue'
import { hasPermission } from '@/utils/permission'

const loading = ref(false)
const userList = ref<UserView[]>([])
const total = ref(0)
const dialogVisible = ref(false)
const currentUserId = ref<number>()
const passwordDialogVisible = ref(false)
const passwordUserId = ref<number>()

const queryParams = reactive<UserSpecification & PageQuery>({
  pageNum: 1,
  pageSize: 10,
  userName: '',
  nickName: '',
  phone: ''
})

// 查询用户列表
const handleQuery = async () => {
  loading.value = true
  try {
    const res = await getUserPage(queryParams)
    userList.value = res.data.rows
    total.value = res.data.totalRowCount
  } catch (error) {
    console.error('查询用户失败：', error)
  } finally {
    loading.value = false
  }
}

// 重置搜索
const handleReset = () => {
  queryParams.userName = ''
  queryParams.nickName = ''
  queryParams.phone = ''
  queryParams.pageNum = 1
  handleQuery()
}

// 新增用户
const handleAdd = () => {
  currentUserId.value = undefined
  dialogVisible.value = true
}

// 编辑用户
const handleEdit = (row: UserView) => {
  currentUserId.value = row.id
  dialogVisible.value = true
}

const handlePasswordChange = (row: UserView) => {
  passwordUserId.value = row.id
  passwordDialogVisible.value = true
}

// 导出用户
const handleExport = async () => {
  try {
    const response = await exportUser({
      userName: queryParams.userName,
      nickName: queryParams.nickName,
      phone: queryParams.phone
    })
    
    // 从响应头获取文件名，如果没有则使用默认文件名
    let fileName = 'user.xlsx';
    const contentDisposition = response.headers['content-disposition'];
    if (contentDisposition) {
      const fileNameMatch = contentDisposition.match(/filename\*=UTF-8''(.+)|filename="?([^"]+)"?/);
      if (fileNameMatch) {
        fileName = decodeURIComponent(fileNameMatch[1] || fileNameMatch[2]) || 'user.xlsx';
      }
    }
    
    // 创建下载链接
    const blob = new Blob([response.data], { 
      type: 'application/vnd.ms-excel' 
    })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = fileName
    link.click()
    window.URL.revokeObjectURL(url)
    
    ElMessage.success('导出成功')
  } catch (error) {
    console.error('导出失败：', error)
  }
}

onMounted(() => {
  handleQuery()
})
</script>

<style scoped>
.user-management {
  min-width: 0;
}

.role-tag {
  margin-right: 8px;
}

</style>
