<template>
  <div class="menu-management">
    <PageHeading
      title="菜单管理"
    />
    <el-card>
      <!-- 操作按钮 -->
      <div v-if="hasPermission('system:menu:add')" class="toolbar">
        <el-button v-permission="'system:menu:add'" type="primary" @click="handleAdd" :icon="Plus">新增菜单</el-button>
      </div>

      <!-- 菜单树表格 -->
      <el-table
        :data="menuTree"
        row-key="id"
        v-loading="loading"
        default-expand-all
      >
        <el-table-column prop="menuName" label="菜单名称" width="200" />
        <el-table-column prop="menuType" label="菜单类型" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.menuType === 'M'" type="primary">目录</el-tag>
            <el-tag v-else-if="row.menuType === 'C'" type="success">菜单</el-tag>
            <el-tag v-else type="info">按钮</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="path" label="路由地址" />
        <el-table-column prop="component" label="组件路径" />
        <el-table-column prop="perms" label="权限标识" />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === '1' ? 'success' : 'danger'">
              {{ row.status === '1' ? '正常' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="hasPermission(['system:menu:edit', 'system:menu:remove'])" label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-permission="'system:menu:edit'" link type="primary" @click="handleEdit(row)" :icon="Edit">编辑</el-button>
            <el-button v-permission="'system:menu:remove'" link type="danger" @click="handleDelete(row)" :icon="Delete">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 菜单表单对话框 -->
    <MenuForm
      v-model:visible="dialogVisible"
      :menu-id="currentMenuId"
      @success="handleQuery"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Edit, Delete } from '@element-plus/icons-vue'
import PageHeading from '@/components/PageHeading.vue'
import { getMenuTree, deleteMenu } from '@/api/menu'
import type { MenuTreeView, MenuSpecification } from '@/types/menu'
import MenuForm from './components/MenuForm.vue'
import { hasPermission } from '@/utils/permission'

const loading = ref(false)
const menuTree = ref<MenuTreeView[]>([])
const dialogVisible = ref(false)
const currentMenuId = ref<number>()

const queryParams = reactive<MenuSpecification>({
  menuName: '',
  status: ''
})

// 查询菜单树
const handleQuery = async () => {
  loading.value = true
  try {
    const res = await getMenuTree(queryParams)
    menuTree.value = res.data
  } catch (error) {
    console.error('查询菜单失败：', error)
  } finally {
    loading.value = false
  }
}

// 新增菜单
const handleAdd = () => {
  currentMenuId.value = undefined
  dialogVisible.value = true
}

// 编辑菜单
const handleEdit = (row: MenuTreeView) => {
  currentMenuId.value = row.id
  dialogVisible.value = true
}

// 删除菜单
const handleDelete = async (row: MenuTreeView) => {
  try {
    await ElMessageBox.confirm(`确定要删除菜单 ${row.menuName} 吗？`, '', {
      type: 'warning'
    })
    
    await deleteMenu([row.id!])
    ElMessage.success('删除成功')
    handleQuery()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败：', error)
    }
  }
}

onMounted(() => {
  handleQuery()
})
</script>

<style scoped>
.menu-management {
  min-width: 0;
}
</style>
