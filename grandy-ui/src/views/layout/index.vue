<template>
  <el-container class="layout-container">
    <el-aside width="200px" class="sidebar">
      <div class="logo">
        <span class="brand-symbol" aria-hidden="true">G</span>
        <div class="brand-copy">
          <strong>Grandy</strong>
        </div>
      </div>
      <el-menu
        :default-active="activeMenu"
        router
        class="sidebar-menu"
      >
        <SidebarMenuItem v-for="menu in userStore.menus" :key="menu.id" :menu="menu" />
      </el-menu>
    </el-aside>
    
    <el-container>
      <el-header class="header">
        <div class="header-content">
          <div class="header-right">
            <el-badge v-if="hasMenuPath('/system/message')" :value="unreadCount" :hidden="unreadCount === 0" class="message-badge">
              <el-button circle text class="notification-button" aria-label="查看消息通知" @click="router.push('/system/message')">
                <el-icon><Bell /></el-icon>
              </el-button>
            </el-badge>
            <el-dropdown @command="handleCommand">
              <span class="user-info">
                <span class="user-avatar"><el-icon><User /></el-icon></span>
                <span v-if="userStore.userInfo?.nickName || userStore.userInfo?.userName" class="user-name">
                  {{ userStore.userInfo?.nickName || userStore.userInfo?.userName }}
                </span>
                <el-icon class="dropdown-indicator"><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="change-password">修改密码</el-dropdown-item>
                  <el-dropdown-item command="logout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
      </el-header>
      
      <el-main class="main-content">
        <router-view v-slot="{ Component }">
          <transition name="el-fade-in-linear" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
    <ChangeOwnPasswordDialog v-model:visible="passwordDialogVisible" />
  </el-container>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/modules/user'
import { getUnreadCount } from '@/api/message'
import SidebarMenuItem from './components/SidebarMenuItem.vue'
import ChangeOwnPasswordDialog from './components/ChangeOwnPasswordDialog.vue'
import { hasMenuPath } from '@/utils/permission'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const unreadCount = ref(0)
const passwordDialogVisible = ref(false)
let unreadTimer: ReturnType<typeof setInterval> | undefined

const activeMenu = computed(() => route.path)

// 获取未读消息数量
const fetchUnreadCount = async () => {
  try {
    const res = await getUnreadCount()
    unreadCount.value = res.data
  } catch (error) {
    console.error('获取未读消息数失败：', error)
  }
}

// 处理下拉菜单命令
const handleCommand = async (command: string) => {
  if (command === 'change-password') {
    passwordDialogVisible.value = true
    return
  }

  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出登录吗？', '', {
        type: 'warning'
      })
      await userStore.handleLogout()
      ElMessage.success('已退出登录')
      router.push('/login')
    } catch (error) {
      // 用户取消
    }
  }
}

onMounted(() => {
  if (!userStore.userInfo) {
    userStore.fetchUserInfo()
  }
  if (hasMenuPath('/system/message')) {
    fetchUnreadCount()
    // 每30秒刷新一次未读消息数
    unreadTimer = setInterval(fetchUnreadCount, 30000)
  }
})

onUnmounted(() => {
  if (unreadTimer) clearInterval(unreadTimer)
})
</script>

<style scoped>
.layout-container {
  height: 100dvh;
  min-height: 100dvh;
  overflow: hidden;
  background: var(--color-background-body);
}

.sidebar {
  flex: 0 0 248px;
  width: 248px;
  background: var(--color-background-surface);
  border-right: 1px solid var(--color-border);
  z-index: 2;
}

.logo {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 82px;
  padding: 0 22px;
  border-bottom: 1px solid #e9eef2;
}

.brand-symbol {
  display: grid;
  flex: 0 0 38px;
  width: 38px;
  height: 38px;
  place-items: center;
  border-radius: 12px;
  background: var(--color-accent-muted);
  color: var(--color-accent);
  font-size: 20px;
  font-weight: 750;
  letter-spacing: -0.06em;
}

.brand-copy {
  display: grid;
  gap: 1px;
}

.brand-copy strong {
  color: var(--color-text-primary);
  font-size: 17px;
  font-weight: 680;
  letter-spacing: -0.035em;
  line-height: 1.2;
}

.sidebar-menu {
  border-right: none;
  background: transparent;
  padding: 18px 12px;
}

:deep(.el-menu-item),
:deep(.el-sub-menu__title) {
  display: flex;
  align-items: center;
  min-height: 46px;
  height: auto;
  margin: 3px 0;
  padding-right: 12px;
  border-radius: 9px;
  color: var(--color-text-secondary) !important;
  font-weight: 550;
  line-height: 1.4;
  transition: background-color var(--transition-fast), color var(--transition-fast);
}

:deep(.el-menu-item:hover),
:deep(.el-sub-menu__title:hover) {
  background: var(--color-overlay-hover) !important;
  color: var(--color-text-primary) !important;
}

:deep(.el-menu-item.is-active) {
  background: var(--color-accent-muted) !important;
  color: var(--color-accent) !important;
  font-weight: 620;
  position: relative;
}

:deep(.el-menu-item.is-active)::before {
  content: "";
  position: absolute;
  left: 3px;
  top: 11px;
  bottom: 11px;
  width: 3px;
  border-radius: 4px;
  background: var(--color-accent);
}

:deep(.el-icon) {
  flex: 0 0 auto;
  font-size: 18px;
  margin-right: 10px;
  color: currentColor;
}

:deep(.el-sub-menu__icon-arrow) {
  right: 11px;
  color: #85939e;
}

.header {
  flex: 0 0 76px;
  height: 76px;
  padding: 0 clamp(20px, 3vw, 36px);
  border-bottom: 1px solid var(--color-border);
  background: var(--color-background-surface);
}

.header-content {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  height: 100%;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 17px;
}

.notification-button {
  width: 38px;
  height: 38px;
  border: 1px solid transparent;
  color: var(--color-text-secondary);
}

.notification-button :deep(.el-icon) {
  margin: 0;
}

.notification-button:hover {
  border-color: var(--color-border);
  background: var(--color-background-muted);
  color: var(--color-text-primary);
}

.message-badge :deep(.el-badge__content) {
  border: 2px solid var(--color-background-surface);
  box-shadow: none;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 9px;
  cursor: pointer;
  padding: 5px 8px 5px 5px;
  border-radius: var(--radius-container);
  transition: background-color var(--transition-fast);
}

.user-info:focus-visible {
  outline: 3px solid rgb(8 104 215 / 34%);
  outline-offset: 2px;
}

.user-info:hover {
  background: var(--color-background-muted);
}

.user-avatar {
  display: grid;
  width: 30px;
  height: 30px;
  place-items: center;
  border-radius: 9px;
  background: #eaf0f5;
  color: #345269;
}

.user-avatar :deep(.el-icon) {
  margin: 0;
  font-size: 16px;
}

.user-name {
  max-width: 140px;
  overflow: hidden;
  color: var(--color-text-primary);
  font-size: 13px;
  font-weight: 560;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dropdown-indicator {
  margin: 0 !important;
  color: #82909c;
  font-size: 13px !important;
}

.main-content {
  height: calc(100dvh - 76px);
  padding: clamp(20px, 3vw, 34px);
  overflow: auto;
  background: var(--color-background-body);
}

@media (max-width: 760px) {
  .sidebar {
    flex: 0 0 68px;
    width: 68px !important;
  }

  .logo {
    justify-content: center;
    padding: 0;
  }

  .brand-copy {
    display: none;
  }

  .sidebar-menu {
    padding: 14px 7px;
  }

  :deep(.el-menu-item),
  :deep(.el-sub-menu__title) {
    justify-content: center;
    padding: 0 !important;
  }

  :deep(.el-menu-item > span),
  :deep(.el-sub-menu__title > span),
  :deep(.el-sub-menu__icon-arrow) {
    display: none;
  }

  :deep(.el-icon) {
    margin: 0;
  }

  .header {
    padding: 0 17px;
  }

  .main-content {
    padding: 21px 16px;
  }
}

@media (max-width: 480px) {
  .header-right {
    gap: 5px;
  }

  .user-name,
  .dropdown-indicator {
    display: none;
  }

  .user-info {
    padding: 4px;
  }

  .main-content {
    padding: 18px 12px;
  }
}
</style>
