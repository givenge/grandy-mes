<template>
  <el-dialog
    v-model="dialogVisible"
    :title="isEdit ? '编辑菜单' : '新增菜单'"
    width="700px"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="100px"
    >
      <el-form-item label="上级菜单">
        <el-tree-select
          v-model="formData.parentId"
          :data="menuTree"
          node-key="id"
          :props="{ children: 'children', label: 'menuName', disabled: 'disabled' }"
          check-strictly
          clearable
          style="width: 100%"
        />
      </el-form-item>
      
      <el-form-item label="菜单类型" prop="menuType">
        <el-radio-group v-model="formData.menuType">
          <el-radio label="M">目录</el-radio>
          <el-radio label="C">菜单</el-radio>
          <el-radio label="F">按钮</el-radio>
        </el-radio-group>
      </el-form-item>
      
      <el-form-item label="菜单名称" prop="menuName">
        <el-input v-model="formData.menuName" />
      </el-form-item>
      
      <el-form-item label="显示顺序" prop="orderNum">
        <el-input-number v-model="formData.orderNum" :min="0" />
      </el-form-item>
      
      <el-form-item label="路由地址" v-if="formData.menuType !== 'F'">
        <el-input v-model="formData.path" />
      </el-form-item>
      
      <el-form-item label="组件路径" v-if="formData.menuType === 'C'">
        <el-input v-model="formData.component" />
      </el-form-item>
      
      <el-form-item label="权限标识">
        <el-input v-model="formData.perms" />
      </el-form-item>
      
      <el-form-item label="菜单图标">
        <el-input v-model="formData.icon" />
      </el-form-item>
      
      <el-form-item label="菜单状态" prop="status">
        <el-radio-group v-model="formData.status">
          <el-radio label="1">正常</el-radio>
          <el-radio label="0">停用</el-radio>
        </el-radio-group>
      </el-form-item>
      
      <el-form-item label="是否外链" v-if="formData.menuType !== 'F'">
        <el-radio-group v-model="formData.frame">
          <el-radio :label="true">是</el-radio>
          <el-radio :label="false">否</el-radio>
        </el-radio-group>
      </el-form-item>
      
      <el-form-item label="是否缓存" v-if="formData.menuType === 'C'">
        <el-radio-group v-model="formData.cache">
          <el-radio :label="true">是</el-radio>
          <el-radio :label="false">否</el-radio>
        </el-radio-group>
      </el-form-item>
      
      <el-form-item label="显示状态">
        <el-radio-group v-model="formData.visible">
          <el-radio label="0">显示</el-radio>
          <el-radio label="1">隐藏</el-radio>
        </el-radio-group>
      </el-form-item>
    </el-form>
    
    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" @click="handleSubmit" :loading="loading">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { addMenu, updateMenu, getMenuTree, getMenuById } from '@/api/menu'
import type { MenuInput, MenuTreeView } from '@/types/menu'

interface Props {
  visible: boolean
  menuId?: number
}

const props = defineProps<Props>()
const emit = defineEmits(['update:visible', 'success'])

const formRef = ref<FormInstance>()
const loading = ref(false)
const menuTree = ref<MenuTreeView[]>([])

const dialogVisible = computed({
  get: () => props.visible,
  set: (val) => emit('update:visible', val)
})

const isEdit = computed(() => !!props.menuId)

const formData = reactive<MenuInput>({
  menuName: '',
  parentId: 0,
  orderNum: 0,
  path: '',
  component: '',
  frame: false,
  cache: false,
  menuType: 'M',
  visible: '0',
  status: '1',
  perms: '',
  icon: ''
})

const formRules: FormRules = {
  menuName: [{ required: true, message: '请输入菜单名称', trigger: 'blur' }],
  menuType: [{ required: true, message: '请选择菜单类型', trigger: 'change' }],
  status: [{ required: true, message: '请选择菜单状态', trigger: 'change' }]
}

// 获取菜单树
const fetchMenuTree = async () => {
  try {
    const res = await getMenuTree();
    let treeData = res.data;
    
    // 递归查找并禁用当前节点及其子节点
    const disableNodeAndChildren = (nodes: MenuTreeView[]) => {
      nodes.forEach(node => {
        if (props.menuId !== undefined && node.id === props.menuId) {
          node.disabled = true;
          // 如果节点被禁用，则所有子节点也应该被禁用（不可选为父级，避免循环引用）
          const disableChildren = (children?: MenuTreeView[]) => {
             children?.forEach(child => {
               child.disabled = true;
               disableChildren(child.children);
             });
          };
          disableChildren(node.children);
        } else if (node.children) {
          disableNodeAndChildren(node.children);
        }
      });
    };
    
    disableNodeAndChildren(treeData);

    menuTree.value = treeData;
  } catch (error) {
    console.error('获取菜单树失败：', error);
  }
};

// 提交表单
const handleSubmit = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const submitData = { ...formData, parentId: formData.parentId || 0 }
        if (isEdit.value) {
          submitData.id = props.menuId
          await updateMenu(submitData)
          ElMessage.success('更新成功')
        } else {
          delete submitData.id
          await addMenu(submitData)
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
  Object.assign(formData, {
    menuName: '',
    parentId: 0,
    orderNum: 0,
    path: '',
    component: '',
    frame: false,
    cache: false,
    menuType: 'M',
    visible: '0',
    status: '1',
    perms: '',
    icon: ''
  })
  delete formData.id
  emit('update:visible', false)
}

// 监听对话框显示
watch(() => props.visible, async (val) => {
  if (val) {
    await fetchMenuTree()
    if (props.menuId) {
      try {
        const res = await getMenuById(props.menuId)
        Object.assign(formData, res.data)
        // 如果 parentId 为 0，在下拉框中显示为空（通过 clearable）
        if (formData.parentId === 0) {
          formData.parentId = undefined
        }
      } catch (error) {
        console.error('获取菜单详情失败：', error)
      }
    }
  }
})
</script>
