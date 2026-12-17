<template>
  <el-container class="layout-container">
    <el-aside :width="sidebarCollapsed ? '68px' : '248px'" class="sidebar" :class="{ collapsed: sidebarCollapsed }">
      <div class="logo">
        <span class="brand-symbol" aria-hidden="true">G</span>
        <div v-show="!sidebarCollapsed" class="brand-copy">
          <strong>Grandy</strong>
        </div>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="sidebarCollapsed"
        :collapse-transition="false"
        router
        class="sidebar-menu"
      >
        <SidebarMenuItem v-for="menu in userStore.menus" :key="menu.id" :menu="menu" />
      </el-menu>
    </el-aside>
    
    <el-container>
      <el-header class="header">
        <div class="header-content">
          <div class="header-left">
            <el-button
              circle
              text
              class="collapse-button"
              :aria-label="sidebarCollapsed ? '展开侧边栏' : '收起侧边栏'"
              @click="toggleSidebar"
            >
              <el-icon><component :is="sidebarCollapsed ? Expand : Fold" /></el-icon>
            </el-button>
          </div>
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

    <!-- 全局无遮罩悬浮 MES AGENT（可拖拽、可缩放、回复时不阻塞主页面任何操作） -->
    <template v-if="canUseAgent">
      <button
        v-show="!agentPanelVisible && route.path !== '/mes/agent'"
        type="button"
        class="agent-fab"
        title="MES AGENT"
        aria-label="打开 MES AGENT"
        @click="openAgentPanel"
      >
        <svg viewBox="0 0 32 32" width="26" height="26" fill="none" xmlns="http://www.w3.org/2000/svg">
          <path
            d="M16 9.5a6.5 6.5 0 1 0 0 13 6.5 6.5 0 0 0 0-13Zm0-2.5v2m0 14v2M7 16h2m14 0h2M9.6 9.6l1.4 1.4m10 10 1.4 1.4m0-12.8-1.4 1.4m-10 10-1.4 1.4"
            stroke="#e0f2fe"
            stroke-width="1.8"
            stroke-linecap="round"
          />
          <circle cx="16" cy="16" r="2.6" fill="#38bdf8" />
          <circle cx="16" cy="16" r="1.1" fill="#ffffff" />
        </svg>
      </button>

      <div
        v-if="agentDrawerMounted"
        v-show="agentPanelVisible && route.path !== '/mes/agent'"
        class="agent-floating-window"
        :class="{ expanded: agentPanelExpanded }"
        :style="floatingStyle"
      >
        <div class="agent-floating-header" @mousedown="startDrag">
          <div class="agent-floating-title">
            <span class="agent-floating-dot" />
            <span>MES AGENT</span>
          </div>
          <div class="agent-floating-actions" @mousedown.stop>
            <button
              type="button"
              class="floating-icon-btn"
              :title="agentPanelExpanded ? '标准尺寸' : '放大窗口'"
              @click="agentPanelExpanded = !agentPanelExpanded"
            >
              <el-icon><FullScreen /></el-icon>
            </button>
            <button
              type="button"
              class="floating-icon-btn"
              title="收起"
              @click="agentPanelVisible = false"
            >
              <el-icon><Minus /></el-icon>
            </button>
          </div>
        </div>
        <div class="agent-floating-body">
          <MesAgentChat compact />
        </div>
      </div>
    </template>
  </el-container>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Fold, Expand, FullScreen, Minus } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/modules/user'
import { getUnreadCount } from '@/api/message'
import SidebarMenuItem from './components/SidebarMenuItem.vue'
import ChangeOwnPasswordDialog from './components/ChangeOwnPasswordDialog.vue'
import MesAgentChat from '@/components/MesAgentChat.vue'
import { hasMenuPath } from '@/utils/permission'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const unreadCount = ref(0)
const passwordDialogVisible = ref(false)
const sidebarCollapsed = ref(localStorage.getItem('sidebarCollapsed') === '1')
const agentPanelVisible = ref(false)
const agentDrawerMounted = ref(false)
const agentPanelExpanded = ref(false)
const panelPos = ref<{ right: number; bottom: number }>({ right: 24, bottom: 24 })
let unreadTimer: ReturnType<typeof setInterval> | undefined

const activeMenu = computed(() => route.path)
const canUseAgent = computed(() => userStore.hasPermission('mes:agent:chat') || hasMenuPath('/mes/agent'))
const floatingStyle = computed(() => ({
  right: `${panelPos.value.right}px`,
  bottom: `${panelPos.value.bottom}px`
}))

function openAgentPanel() {
  agentDrawerMounted.value = true
  agentPanelVisible.value = true
}

function startDrag(e: MouseEvent) {
  const startX = e.clientX
  const startY = e.clientY
  const initRight = panelPos.value.right
  const initBottom = panelPos.value.bottom

  const onMove = (ev: MouseEvent) => {
    const dx = ev.clientX - startX
    const dy = ev.clientY - startY
    const nextRight = Math.max(8, Math.min(window.innerWidth - 340, initRight - dx))
    const nextBottom = Math.max(8, Math.min(window.innerHeight - 120, initBottom - dy))
    panelPos.value = { right: nextRight, bottom: nextBottom }
  }
  const onUp = () => {
    window.removeEventListener('mousemove', onMove)
    window.removeEventListener('mouseup', onUp)
  }
  window.addEventListener('mousemove', onMove)
  window.addEventListener('mouseup', onUp)
}

function toggleSidebar() {
  sidebarCollapsed.value = !sidebarCollapsed.value
  localStorage.setItem('sidebarCollapsed', sidebarCollapsed.value ? '1' : '0')
}

// 获取未读消息数量
const fetchUnreadCount = async () => {
  if (!userStore.token) return
  try {
    const res = await getUnreadCount()
    unreadCount.value = res.data
  } catch {
    // 忽略登出或会话失效竞态错误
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
      if (unreadTimer) {
        clearInterval(unreadTimer)
        unreadTimer = undefined
      }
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
    window.addEventListener('message-unread-updated', fetchUnreadCount)
  }
})

onUnmounted(() => {
  if (unreadTimer) clearInterval(unreadTimer)
  window.removeEventListener('message-unread-updated', fetchUnreadCount)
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
  flex: 0 0 auto;
  background: var(--color-background-surface);
  border-right: 1px solid var(--color-border);
  z-index: 2;
  transition: width 0.2s ease;
  overflow-x: hidden;
}

.sidebar.collapsed .logo {
  justify-content: center;
  padding: 0;
}

.sidebar.collapsed .sidebar-menu {
  padding: 14px 7px;
}

.sidebar.collapsed :deep(.el-menu-item),
.sidebar.collapsed :deep(.el-sub-menu__title) {
  justify-content: center;
  padding: 0 !important;
}

.sidebar.collapsed :deep(.el-icon) {
  margin: 0;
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
  justify-content: space-between;
  align-items: center;
  height: 100%;
}

.header-left {
  display: flex;
  align-items: center;
}

.collapse-button {
  width: 36px;
  height: 36px;
  color: var(--color-text-secondary);
}

.collapse-button :deep(.el-icon) {
  margin: 0;
  font-size: 18px;
}

.collapse-button:hover {
  background: var(--color-background-muted);
  color: var(--color-text-primary);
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

.agent-fab {
  position: fixed;
  right: 26px;
  bottom: 26px;
  width: 52px;
  height: 52px;
  border-radius: 16px;
  border: none;
  background: linear-gradient(135deg, #0f172a 0%, #1d4ed8 55%, #06b6d4 100%);
  box-shadow: 0 8px 24px rgba(29, 78, 216, 0.34);
  cursor: pointer;
  display: inline-grid;
  place-items: center;
  z-index: 1500;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.agent-fab:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 28px rgba(29, 78, 216, 0.42);
}

.agent-floating-window {
  position: fixed;
  width: 430px;
  height: min(640px, calc(100dvh - 48px));
  background: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 14px;
  box-shadow: 0 16px 48px rgba(15, 23, 42, 0.16), 0 4px 12px rgba(15, 23, 42, 0.08);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  z-index: 1600;
  transition: width 0.2s ease, height 0.2s ease;
}

.agent-floating-window.expanded {
  width: min(680px, calc(100vw - 48px));
  height: min(780px, calc(100dvh - 48px));
}

.agent-floating-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 11px 14px;
  background: #ffffff;
  border-bottom: 1px solid #f0f1f4;
  cursor: move;
  user-select: none;
}

.agent-floating-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13.5px;
  font-weight: 650;
  color: #0f172a;
  letter-spacing: 0.02em;
}

.agent-floating-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: linear-gradient(135deg, #1d4ed8, #06b6d4);
}

.agent-floating-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

.floating-icon-btn {
  appearance: none;
  border: none;
  background: transparent;
  width: 28px;
  height: 28px;
  border-radius: 6px;
  color: #64748b;
  cursor: pointer;
  display: inline-grid;
  place-items: center;
}

.floating-icon-btn :deep(.el-icon) {
  margin: 0 !important;
  font-size: 14px;
}

.floating-icon-btn:hover {
  background: #f1f5f9;
  color: #0f172a;
}

.agent-floating-body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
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
