<template>
  <div class="role-management">
    <PageHeading
      title="角色管理"
    />
    <el-card>
      <!-- 搜索表单 -->
      <el-form :model="queryParams" :inline="true" class="search-form">
        <el-form-item label="角色名称">
          <el-input v-model="queryParams.roleName" clearable />
        </el-form-item>
        <el-form-item label="角色标识">
          <el-input v-model="queryParams.roleKey" clearable />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" clearable>
            <el-option label="正常" value="1" />
            <el-option label="停用" value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery" :icon="Search">搜索</el-button>
          <el-button @click="handleReset" :icon="Refresh">重置</el-button>
        </el-form-item>
      </el-form>

      <!-- 操作按钮 -->
      <div v-if="hasPermission(['system:role:add', 'system:role:remove'])" class="toolbar">
        <el-button v-permission="'system:role:add'" type="primary" @click="handleAdd" :icon="Plus">新增角色</el-button>
        <el-button
          v-permission="'system:role:remove'"
          type="danger"
          :disabled="selectedIds.length === 0"
          @click="handleBatchDelete"
          :icon="Delete"
        >
          批量删除
        </el-button>
      </div>

      <!-- 角色表格 -->
      <el-table
        :data="roleList"
        v-loading="loading"
        @selection-change="handleSelectionChange"
      >
        <el-table-column v-if="hasPermission('system:role:remove')" type="selection" width="55" />
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="roleName" label="角色名称" />
        <el-table-column prop="roleKey" label="角色标识" />
        <el-table-column prop="roleSort" label="显示顺序" width="100" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === '1' ? 'success' : 'danger'">
              {{ row.status === '1' ? '正常' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column v-if="hasPermission(['system:role:edit', 'system:role:remove'])" label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-permission="'system:role:edit'" link type="primary" @click="handleEdit(row)" :icon="Edit">编辑</el-button>
            <el-button v-permission="'system:role:remove'" link type="danger" @click="handleDelete(row)" :icon="Delete">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 角色表单对话框 -->
    <RoleForm
      v-model:visible="dialogVisible"
      :role-id="currentRoleId"
      @success="handleQuery"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus, Delete, Edit } from '@element-plus/icons-vue'
import PageHeading from '@/components/PageHeading.vue'
import { getRoleList, deleteRole } from '@/api/role'
import type { RoleView, RoleSpecification } from '@/types/role'
import RoleForm from './components/RoleForm.vue'
import { hasPermission } from '@/utils/permission'

const loading = ref(false)
const roleList = ref<RoleView[]>([])
const dialogVisible = ref(false)
const currentRoleId = ref<number>()
const selectedIds = ref<number[]>([])

const queryParams = reactive<RoleSpecification>({
  roleName: '',
  roleKey: '',
  status: ''
})

// 查询角色列表
const handleQuery = async () => {
  loading.value = true
  try {
    const res = await getRoleList(queryParams)
    roleList.value = res.data
  } catch (error) {
    console.error('查询角色失败：', error)
  } finally {
    loading.value = false
  }
}

// 重置搜索
const handleReset = () => {
  queryParams.roleName = ''
  queryParams.roleKey = ''
  queryParams.status = ''
  handleQuery()
}

// 新增角色
const handleAdd = () => {
  currentRoleId.value = undefined
  dialogVisible.value = true
}

// 编辑角色
const handleEdit = (row: RoleView) => {
  currentRoleId.value = row.id
  dialogVisible.value = true
}

// 删除角色
const handleDelete = async (row: RoleView) => {
  try {
    await ElMessageBox.confirm(`确定要删除角色 ${row.roleName} 吗？`, '', {
      type: 'warning'
    })
    
    await deleteRole([row.id])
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
    await ElMessageBox.confirm('确定要删除选中的角色吗？', '', {
      type: 'warning'
    })
    
    await deleteRole(selectedIds.value)
    ElMessage.success('删除成功')
    handleQuery()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('批量删除失败：', error)
    }
  }
}

// 选择变化
const handleSelectionChange = (selection: RoleView[]) => {
  selectedIds.value = selection.map(item => item.id)
}

onMounted(() => {
  handleQuery()
})
</script>

<style scoped>
.role-management {
  min-width: 0;
}
</style>
