import { createRouter, createWebHistory } from 'vue-router'
import SmartAG from '../views/SmartAG.vue'
import Login from '../views/Login.vue'
import UserManage from '@/views/UserManage.vue'
import Traceability from '../views/Traceability.vue'
import FarmingManagement from '../views/FarmingManagement.vue'
import AssignedTasks from '../views/AssignedTasks.vue'
import MyTasks from '../views/MyTasks.vue'
import AiAdvisor from '../views/AiAdvisor.vue'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: Login
  },
  {
    path: '/smartag',
    name: 'SmartAG',
    component: SmartAG,
    meta: {
      requiresAuth: true  // 需要登录才能访问
    }
  },
  {
    path: '/ai-advisor',
    name: 'AiAdvisor',
    component: AiAdvisor,
    meta: { requiresAuth: true }
  },
  {
    path: '/',
    redirect: '/smartag'  // 根路径重定向到主页
  },
  {
    path: '/user-manage',
    name: 'UserManage',
    component: UserManage
  },
  {
    path: '/traceability',
    name: 'Traceability',
    component: Traceability,
    meta: {
      requiresAuth: true
    }
  },
  {
    path: '/farming-management',
    name: 'FarmingManagement',
    component: FarmingManagement,
    meta: {
      requiresAuth: true
    }
  },
  {
    path: '/assigned-tasks',
    name: 'AssignedTasks',
    component: AssignedTasks,
    meta: { requiresAuth: true }
  },
  {
    path: '/my-tasks',
    name: 'MyTasks',
    component: MyTasks,
    meta: { requiresAuth: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

// 路由守卫 - 检查登录状态
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')

  if (to.meta.requiresAuth && !token) {
    // 需要登录但未登录，跳转到登录页
    next('/login')
  } else {
    next()
  }
})

export default router;
