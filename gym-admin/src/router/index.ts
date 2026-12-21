import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录', public: true },
  },
  {
    path: '/',
    component: () => import('@/layout/AdminLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '首页概览', icon: 'Odometer' },
      },
      {
        path: 'member',
        name: 'member',
        component: () => import('@/views/Member.vue'),
        meta: { title: '会员管理', icon: 'User' },
      },
      {
        path: 'coach',
        name: 'coach',
        component: () => import('@/views/Coach.vue'),
        meta: { title: '教练管理', icon: 'UserFilled' },
      },
      {
        path: 'course',
        name: 'course',
        component: () => import('@/views/Course.vue'),
        meta: { title: '课程管理', icon: 'Notebook' },
      },
      {
        path: 'schedule',
        name: 'schedule',
        component: () => import('@/views/Schedule.vue'),
        meta: { title: '排期管理', icon: 'Calendar' },
      },
      {
        path: 'booking',
        name: 'booking',
        component: () => import('@/views/Booking.vue'),
        meta: { title: '预约管理', icon: 'Tickets' },
      },
      {
        path: 'checkin',
        name: 'checkin',
        component: () => import('@/views/Checkin.vue'),
        meta: { title: '签到核销', icon: 'CircleCheck' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard',
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.meta.public) {
    if (to.path === '/login' && auth.isLoggedIn) {
      return '/dashboard'
    }
    return true
  }
  if (!auth.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  return true
})

router.afterEach((to) => {
  const title = to.meta.title as string | undefined
  document.title = title ? `${title} - 24hFitness 管理后台` : '24hFitness 管理后台'
})

export default router
