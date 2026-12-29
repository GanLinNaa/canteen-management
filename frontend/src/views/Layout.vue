<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">
        <el-icon class="logo-icon"><Dish /></el-icon>
        <span>食堂管理系统</span>
      </div>
      <el-menu :default-active="$route.path" router class="menu">
        <el-menu-item index="/dashboard">
          <el-icon><HomeFilled /></el-icon>
          <span>数据概览</span>
        </el-menu-item>
        <el-menu-item index="/dish">
          <el-icon><ForkSpoon /></el-icon>
          <span>菜品管理</span>
        </el-menu-item>
        <el-menu-item index="/rule">
          <el-icon><Setting /></el-icon>
          <span>规则设置</span>
        </el-menu-item>
        <el-menu-item index="/quarter">
          <el-icon><Collection /></el-icon>
          <span>季度管理</span>
        </el-menu-item>
        <el-menu-item index="/week-menu">
          <el-icon><Calendar /></el-icon>
          <span>周食谱</span>
        </el-menu-item>
      </el-menu>
      <div class="aside-footer">
        <span>食堂管理 v1.0</span>
      </div>
    </el-aside>

    <el-container class="right-container">
      <el-header class="header">
        <div class="header-left">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item>{{ $route.meta.title }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="30" class="avatar">{{ avatarText }}</el-avatar>
              <span class="nickname">{{ userStore.nickname || userStore.username }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout" divided>
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../store/user'
import { ElMessageBox } from 'element-plus'

const router = useRouter()
const userStore = useUserStore()

const avatarText = computed(() => {
  const name = userStore.nickname || userStore.username || '管'
  return name.charAt(0).toUpperCase()
})

const handleCommand = (command) => {
  if (command === 'logout') {
    ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
      .then(() => {
        userStore.logout()
        router.push('/login')
      })
      .catch(() => {})
  }
}
</script>

<style scoped>
.layout {
  height: 100%;
}

.aside {
  background: linear-gradient(180deg, #2b2f3a 0%, #1f232c 100%);
  display: flex;
  flex-direction: column;
}

.logo {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #fff;
  font-size: 18px;
  font-weight: 600;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}
.logo-icon {
  font-size: 24px;
  color: var(--el-color-primary);
}

.menu {
  flex: 1;
  border-right: none;
  background: transparent;
  --el-menu-bg-color: transparent;
  --el-menu-text-color: #a7abb4;
  --el-menu-hover-bg-color: rgba(255, 255, 255, 0.06);
  --el-menu-active-color: #fff;
  padding: 12px 8px;
}
.menu :deep(.el-menu-item) {
  height: 48px;
  line-height: 48px;
  border-radius: 8px;
  margin-bottom: 4px;
}
.menu :deep(.el-menu-item.is-active) {
  background: var(--el-color-primary);
  color: #fff;
}
.menu :deep(.el-menu-item .el-icon) {
  margin-right: 8px;
}

.aside-footer {
  padding: 16px;
  text-align: center;
  color: #5f6470;
  font-size: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.right-container {
  background: #f5f6f8;
}

.header {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  z-index: 10;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
}
.avatar {
  background: var(--el-color-primary);
  color: #fff;
  font-weight: 600;
}
.nickname {
  color: #333;
  font-size: 14px;
}

.main {
  padding: 20px;
  overflow-y: auto;
}

/* 页面切换过渡动画 */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
