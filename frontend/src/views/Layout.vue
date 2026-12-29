<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">食堂管理系统</div>
      <el-menu :default-active="$route.path" router background-color="#001529" text-color="#rgba(255,255,255,0.7)" active-text-color="#fff">
        <el-menu-item index="/dish">
          <span>🍱 菜品管理</span>
        </el-menu-item>
        <el-menu-item index="/rule">
          <span>⚙️ 规则设置</span>
        </el-menu-item>
        <el-menu-item index="/week-menu">
          <span>📅 周食谱</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <span class="title">{{ $route.meta.title }}</span>
        <div class="right">
          <span class="nickname">{{ userStore.nickname || userStore.username }}</span>
          <el-button link type="primary" @click="handleLogout">退出登录</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useUserStore } from '../store/user'
import { ElMessageBox } from 'element-plus'

const router = useRouter()
const userStore = useUserStore()

const handleLogout = () => {
  ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
    .then(() => {
      userStore.logout()
      router.push('/login')
    })
    .catch(() => {})
}
</script>

<style scoped>
.layout {
  height: 100%;
}
.aside {
  background-color: #001529;
}
.logo {
  height: 60px;
  line-height: 60px;
  text-align: center;
  color: #fff;
  font-size: 18px;
  font-weight: bold;
}
.aside :deep(.el-menu) {
  border-right: none;
}
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #eee;
  background: #fff;
}
.title {
  font-size: 18px;
  font-weight: bold;
}
.right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.nickname {
  color: #666;
}
.main {
  background: #f5f6f8;
}
</style>
