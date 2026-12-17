<template>
  <main class="dashboard">
    <PageHeading title="系统概览" />

    <div class="dashboard-grid">
      <router-link
        v-if="hasMenuPath('/system/message')"
        class="message-card"
        to="/system/message"
        :aria-label="`未读消息 ${unreadCount} 条`"
      >
        <span class="message-card__icon"><el-icon><Bell /></el-icon></span>
        <span class="message-card__copy">
          <strong>{{ unreadCount }}</strong>
          <span>条未读</span>
        </span>
        <el-icon class="message-card__arrow"><ArrowRight /></el-icon>
      </router-link>

      <nav v-if="visibleQuickLinks.length" class="quick-links" aria-label="管理页面">
        <router-link
          v-for="item in visibleQuickLinks"
          :key="item.to"
          class="quick-link"
          :to="item.to"
        >
          <span class="quick-link__icon"><el-icon><component :is="item.icon" /></el-icon></span>
          <strong>{{ item.label }}</strong>
          <el-icon class="quick-link__arrow"><ArrowRight /></el-icon>
        </router-link>
      </nav>
    </div>
  </main>
</template>

<script setup lang="ts">
import { computed, ref, onMounted } from 'vue'
import { getUnreadCount } from '@/api/message'
import PageHeading from '@/components/PageHeading.vue'
import { hasMenuPath } from '@/utils/permission'

const quickLinks = [
  { to: '/system/user', label: '用户管理', icon: 'User' },
  { to: '/system/role', label: '角色管理', icon: 'Key' },
  { to: '/system/menu', label: '菜单管理', icon: 'Menu' },
  { to: '/system/operLog', label: '操作日志', icon: 'Document' }
]

const visibleQuickLinks = computed(() =>
  quickLinks.filter((item) => hasMenuPath(item.to))
)

const unreadCount = ref(0)

const fetchUnreadCount = async () => {
  try {
    const res = await getUnreadCount()
    unreadCount.value = res.data
  } catch (error) {
    console.error('获取未读消息数失败：', error)
  }
}

onMounted(() => {
  if (hasMenuPath('/system/message')) {
    fetchUnreadCount()
  }
})
</script>

<style scoped>
.dashboard {
  min-width: 0;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: minmax(220px, 0.62fr) minmax(0, 1.38fr);
  gap: 16px;
}

.message-card {
  display: flex;
  min-height: 190px;
  align-items: center;
  gap: 15px;
  padding: 24px;
  border: 1px solid #d7e4ee;
  border-radius: var(--radius-page);
  background:
    radial-gradient(ellipse at 100% 0%, rgb(8 104 215 / 10%), transparent 58%),
    #edf4fa;
  color: inherit;
  text-decoration: none;
  transition: border-color var(--transition-normal), transform var(--transition-normal);
}

.message-card:hover {
  transform: translateY(-2px);
  border-color: #b9cddd;
}

.message-card__icon,
.quick-link__icon {
  display: grid;
  width: 40px;
  height: 40px;
  flex: 0 0 auto;
  place-items: center;
  border-radius: 11px;
  background: var(--color-background-surface);
  color: var(--color-accent);
  font-size: 18px;
}

.message-card__copy {
  display: grid;
  flex: 1;
  gap: 3px;
}

.message-card__copy strong {
  color: var(--color-text-primary);
  font-size: 38px;
  font-weight: 670;
  letter-spacing: -0.055em;
  line-height: 1;
}

.message-card__copy span {
  color: var(--color-text-secondary);
  font-size: 12px;
}

.message-card__arrow,
.quick-link__arrow {
  flex: 0 0 auto;
  color: #8393a0;
  font-size: 14px;
  transition: color var(--transition-fast), transform var(--transition-fast);
}

.message-card:hover .message-card__arrow,
.quick-link:hover .quick-link__arrow {
  transform: translateX(2px);
  color: var(--color-accent);
}

.quick-links {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.quick-link {
  display: flex;
  min-width: 0;
  min-height: 88px;
  align-items: center;
  gap: 12px;
  padding: 16px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-container);
  background: var(--color-background-surface);
  color: inherit;
  text-decoration: none;
  transition: border-color var(--transition-normal), background-color var(--transition-normal), transform var(--transition-normal);
}

.quick-link:hover {
  transform: translateY(-2px);
  border-color: #b9cddd;
  background: #fbfdff;
}

.quick-link__icon {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: var(--color-accent-muted);
}

.quick-link strong {
  min-width: 0;
  flex: 1;
  color: var(--color-text-primary);
  font-size: 13px;
  font-weight: 620;
}

@media (max-width: 760px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }

  .message-card {
    min-height: 110px;
  }
}

@media (max-width: 480px) {
  .quick-links {
    grid-template-columns: 1fr;
    gap: 9px;
  }

  .quick-link {
    min-height: 74px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .message-card:hover,
  .quick-link:hover {
    transform: none;
  }
}
</style>
