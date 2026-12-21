<template>
  <el-container class="layout">
    <el-aside width="220px" class="layout-aside">
      <div class="logo">
        <span class="logo-mark">24</span>
        <div>
          <div class="logo-title">24hFitness</div>
          <div class="logo-sub">管理后台</div>
        </div>
      </div>
      <el-menu
        :default-active="route.path"
        router
        background-color="#111827"
        text-color="#cbd5e1"
        active-text-color="#ffffff"
        class="layout-menu"
      >
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container class="layout-right">
      <el-header class="layout-header">
        <div class="header-title">{{ route.meta.title }}</div>
        <el-dropdown @command="handleCommand">
          <span class="admin-trigger">
            <el-avatar :size="28" class="admin-avatar">
              {{ adminName.slice(0, 1) }}
            </el-avatar>
            <span>{{ adminName }}</span>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const menus = [
  { path: '/dashboard', title: '首页概览', icon: 'Odometer' },
  { path: '/member', title: '会员管理', icon: 'User' },
  { path: '/coach', title: '教练管理', icon: 'UserFilled' },
  { path: '/course', title: '课程管理', icon: 'Notebook' },
  { path: '/schedule', title: '排期管理', icon: 'Calendar' },
  { path: '/booking', title: '预约管理', icon: 'Tickets' },
  { path: '/checkin', title: '签到核销', icon: 'CircleCheck' },
]

const adminName = computed(() => auth.admin?.nickname || auth.admin?.username || '管理员')

const handleCommand = async (command: string) => {
  if (command !== 'logout') {
    return
  }
  try {
    await ElMessageBox.confirm('确认退出登录？', '提示', { type: 'warning' })
  } catch {
    return
  }
  auth.clear()
  ElMessage.success('已退出登录')
  router.replace('/login')
}
</script>

<style scoped>
.layout {
  height: 100vh;
}

.layout-aside {
  background: #111827;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 64px;
  padding: 0 18px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.logo-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: #22c55e;
  color: #fff;
  font-weight: 700;
  font-size: 15px;
}

.logo-title {
  color: #ffffff;
  font-size: 16px;
  font-weight: 600;
  line-height: 1.2;
}

.logo-sub {
  color: #9ca3af;
  font-size: 12px;
  margin-top: 2px;
}

.layout-menu {
  border-right: none;
  flex: 1;
  padding-top: 8px;
}

.layout-menu :deep(.el-menu-item.is-active) {
  background-color: #1f2937;
  border-right: 3px solid #22c55e;
}

.layout-right {
  min-width: 0;
}

.layout-header {
  height: 56px;
  background: #ffffff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  border-bottom: 1px solid #e5e7eb;
}

.header-title {
  font-size: 16px;
  font-weight: 600;
  color: #111827;
}

.admin-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #374151;
  outline: none;
}

.admin-avatar {
  background: #111827;
  color: #fff;
  font-size: 13px;
}

.layout-main {
  padding: 20px;
  background: #f5f6f8;
  overflow-y: auto;
}
</style>
