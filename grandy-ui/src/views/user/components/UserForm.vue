<template>
  <el-dialog
    v-model="dialogVisible"
    :title="isEdit ? '编辑用户' : '新增用户'"
    width="600px"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="100px"
    >
      <el-form-item label="用户名" prop="userName" v-if="!isEdit">
        <el-input v-model="formData.userName" />
      </el-form-item>
      
      <el-form-item label="昵称" prop="nickName">
        <el-input v-model="formData.nickName" />
      </el-form-item>
      
      <el-form-item label="手机号" prop="phone" v-if="!isEdit">
        <el-input v-model="formData.phone" />
      </el-form-item>
      
      <el-form-item label="密码" prop="password" v-if="!isEdit">
        <el-input
          v-model="formData.password"
          type="password"
          show-password
        />
      </el-form-item>
      
      <el-form-item label="性别" prop="sex">
        <el-radio-group v-model="formData.sex">
          <el-radio :label="1">男</el-radio>
          <el-radio :label="0">女</el-radio>
          <el-radio >未知</el-radio>
        </el-radio-group>
      </el-form-item>
      
      <el-form-item label="角色" prop="roleIds">
        <el-select v-model="formData.roleIds" multiple style="width: 100%">
          <el-option
            v-for="role in roleList"
            :key="role.id"
            :label="role.roleName"
            :value="role.id"
          />
        </el-select>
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
import { addUser, updateUser, getUserById } from '@/api/user'
import { getRoleList } from '@/api/role'
import type { UserInput, UserUpdateInput } from '@/types/user'
import type { RoleView } from '@/types/role'

interface Props {
  visible: boolean
  userId?: number
}

const props = defineProps<Props>()
const emit = defineEmits(['update:visible', 'success'])

const formRef = ref<FormInstance>()
const loading = ref(false)
const roleList = ref<RoleView[]>([])

const dialogVisible = computed({
  get: () => props.visible,
  set: (val) => emit('update:visible', val)
})

const isEdit = computed(() => !!props.userId)

const formData = reactive<Partial<UserInput & UserUpdateInput>>({
  userName: '',
  nickName: '',
  phone: '',
  password: '',
  sex: 0,
  roleIds: []
})

const formRules: FormRules = {
  userName: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  nickName: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 8, max: 32, message: '密码长度在 8 到 32 个字符', trigger: 'blur' }
  ],
  roleIds: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

const fetchRoleList = async () => {
  try {
    const res = await getRoleList()
    roleList.value = res.data
  } catch (error) {
    console.error('获取角色列表失败：', error)
  }
}

// 提交表单
const handleSubmit = async () => {
    if (!formRef.value) return

    await formRef.value.validate(async (valid) => {
        if (valid) {
            loading.value = true
            try {
                if (isEdit.value) {
                    await updateUser(formData as UserUpdateInput)
                    ElMessage.success('更新成功')
                } else {
                    await addUser(formData as UserInput)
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
        userName: '',
        nickName: '',
        phone: '',
        password: '',
        sex: 0,
        roleIds: []
    })
    delete formData.id
    emit('update:visible', false)
}

// 监听对话框显示
watch(() => props.visible, async (val) => {
  if (val) {
    loading.value = true
    try {
      // 先获取角色列表
      await fetchRoleList()
      
      if (props.userId) {
        const res = await getUserById(props.userId)
        // 关键：映射角色对象数组为 ID 数组
        const roleIds = res.data.roles ? res.data.roles.map((r: any) => r.id) : []
        
        Object.assign(formData, {
          ...res.data,
          roleIds
        })
      }
    } catch (error) {
      console.error('获取用户数据失败：', error)
    } finally {
      loading.value = false
    }
  }
})
</script>
