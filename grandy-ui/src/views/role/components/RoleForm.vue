<template>
  <el-dialog
    v-model="dialogVisible"
    :title="isEdit ? '编辑角色' : '新增角色'"
    width="600px"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="100px"
    >
      <el-form-item label="角色名称" prop="roleName">
        <el-input v-model="formData.roleName" />
      </el-form-item>
      
      <el-form-item label="角色标识" prop="roleKey">
        <el-input v-model="formData.roleKey" />
      </el-form-item>
      
      <el-form-item label="显示顺序" prop="roleSort">
        <el-input-number v-model="formData.roleSort" :min="0" />
      </el-form-item>
      
      <el-form-item label="状态" prop="status">
        <el-radio-group v-model="formData.status">
          <el-radio label="1">正常</el-radio>
          <el-radio label="0">停用</el-radio>
        </el-radio-group>
      </el-form-item>
      
      <el-form-item label="菜单权限" prop="menuIds">
        <el-tree
          ref="menuTreeRef"
          :data="menuTree"
          show-checkbox
          check-strictly
          node-key="id"
          :props="{ children: 'children', label: 'menuName' }"
          default-expand-all
          @check="handleMenuCheck"
        />
      </el-form-item>
    </el-form>
    
    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" @click="handleSubmit" :loading="loading">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch, nextTick } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { addRole, updateRole, getRoleById } from '@/api/role'
import { getMenuTree } from '@/api/menu'
import type { RoleInput } from '@/types/role'
import type { MenuTreeView } from '@/types/menu'

interface Props {
  visible: boolean
  roleId?: number
}

const props = defineProps<Props>()
const emit = defineEmits(['update:visible', 'success'])

const formRef = ref<FormInstance>()
const menuTreeRef = ref<any>()
const loading = ref(false)
const menuTree = ref<MenuTreeView[]>([])

const dialogVisible = computed({
  get: () => props.visible,
  set: (val) => emit('update:visible', val)
})

const isEdit = computed(() => !!props.roleId)

const formData = reactive<RoleInput>({
  roleName: '',
  roleKey: '',
  roleSort: 0,
  status: '1',
  menuIds: []
})

const formRules: FormRules = {
  roleName: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  roleKey: [{ required: true, message: '请输入角色标识', trigger: 'blur' }]
}

// 获取菜单树
const fetchMenuTree = async () => {
  try {
    const res = await getMenuTree()
    menuTree.value = res.data
  } catch (error) {
    console.error('获取菜单树失败：', error)
  }
}

// 提交表单
const handleSubmit = async () => {
  if (!formRef.value || !menuTreeRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        // 获取选中的菜单ID并过滤掉 null/undefined
        const checkedKeys = menuTreeRef.value.getCheckedKeys()
        formData.menuIds = checkedKeys.filter((id: number | null | undefined) => id != null)
        if (isEdit.value) {
          formData.id = props.roleId
          await updateRole(formData)
          ElMessage.success('更新成功')
        } else {
          await addRole(formData)
          ElMessage.success('新增成功')
        }
        emit('success')
        handleClose()
      } catch (error) {
        console.error('操作失败：', error)
      } finally {
        loading.value = false
      }
    }
  })
}

// 关闭对话框
const handleClose = () => {
  formRef.value?.resetFields()
  menuTreeRef.value?.setCheckedKeys([])
  Object.assign(formData, {
    roleName: '',
    roleKey: '',
    roleSort: 0,
    status: '1',
    menuIds: []
  })
  delete formData.id
  emit('update:visible', false)
}

// 查找指定节点的所有祖先节点 ID
const getAncestorIds = (
  nodes: MenuTreeView[],
  targetId: number,
  ancestors: number[] = []
): number[] | null => {
  for (const node of nodes) {
    if (node.id === targetId) {
      return ancestors
    }
    if (node.children?.length && node.id != null) {
      const found = getAncestorIds(node.children, targetId, [...ancestors, node.id])
      if (found) return found
    }
  }
  return null
}

// 收集指定节点的所有后代节点 ID
const getDescendantIds = (node: MenuTreeView, acc: number[] = []): number[] => {
  for (const child of node.children || []) {
    if (child.id != null) {
      acc.push(child.id)
    }
    getDescendantIds(child, acc)
  }
  return acc
}

// 菜单树勾选联动：勾选子节点自动勾选上级，取消父节点自动取消所有下级，勾选父节点不强制全选子按钮
const handleMenuCheck = (node: MenuTreeView, { checkedKeys }: { checkedKeys: number[] }) => {
  if (!menuTreeRef.value || node.id == null) return

  const nextChecked = new Set<number>(checkedKeys)
  const isChecked = nextChecked.has(node.id)

  if (isChecked) {
    const ancestors = getAncestorIds(menuTree.value, node.id) || []
    for (const id of ancestors) {
      nextChecked.add(id)
    }
  } else {
    for (const id of getDescendantIds(node)) {
      nextChecked.delete(id)
    }
  }

  menuTreeRef.value.setCheckedKeys(Array.from(nextChecked))
}

// 监听对话框显示
watch(() => props.visible, async (val) => {
  if (val) {
    // 确保菜单树加载完成
    await fetchMenuTree()
    if (props.roleId) {
      try {
        const res = await getRoleById(props.roleId)
        const roleData = res.data
        // 将 menus 对象列表转换为 id 列表
        if (roleData.menus) {
          formData.menuIds = roleData.menus.map((m: any) => m.id)
        }
        Object.assign(formData, roleData)
        
        // 设置菜单选中状态（严格模式下直接回显所有已授权节点）
        await nextTick()
        menuTreeRef.value?.setCheckedKeys(formData.menuIds || [])
      } catch (error) {
        console.error('获取角色详情失败：', error)
      }
    }
  }
})
</script>
