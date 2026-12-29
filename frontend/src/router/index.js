import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue')
  },
  {
    path: '/',
    component: () => import('../views/Layout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('../views/Dashboard.vue'),
        meta: { title: '数据概览' }
      },
      {
        path: 'dish',
        name: 'Dish',
        component: () => import('../views/DishManage.vue'),
        meta: { title: '菜品管理' }
      },
      {
        path: 'rule',
        name: 'Rule',
        component: () => import('../views/RuleSetting.vue'),
        meta: { title: '规则设置' }
      },
      {
        path: 'quarter',
        name: 'Quarter',
        component: () => import('../views/QuarterManage.vue'),
        meta: { title: '季度管理' }
      },
      {
        path: 'week-menu',
        name: 'WeekMenu',
        component: () => import('../views/WeekMenu.vue'),
        meta: { title: '周食谱' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫：未登录跳转登录页
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  if (to.path !== '/login' && !token) {
    next('/login')
  } else if (to.path === '/login' && token) {
    next('/')
  } else {
    next()
  }
})

export default router
