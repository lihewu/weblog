import { createRouter, createWebHistory } from 'vue-router'
import { useSession } from '@/stores/session'
import { errorText } from '@/api/request'

let loginNotice = ''

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: { name: 'login' } },
    { path: '/admin', redirect: { name: 'dashboard' } },
    {
      path: '/admin/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { title: '管理员登录' },
      props: () => ({ initialNotice: loginNotice }),
    },
    {
      path: '/admin/dashboard',
      name: 'dashboard',
      component: () => import('@/views/DashboardView.vue'),
      meta: { title: '管理后台', requiresAuth: true },
    },
    {
      path: '/:pathMatch(.*)*',
      name: 'not-found',
      component: () => import('@/views/NotFoundView.vue'),
      meta: { title: '页面未找到' },
    },
  ],
})

router.beforeEach(async (to) => {
  if (!to.meta.requiresAuth && to.name !== 'login') return
  const session = useSession()
  // 守卫刚刚查询过会话，跳转登录页时沿用这次结果。
  if (to.name === 'login' && to.redirectedFrom && loginNotice) return
  loginNotice = ''
  try {
    await session.restore()
  } catch (error) {
    if (to.meta.requiresAuth) loginNotice = errorText(error)
  }
  if (to.meta.requiresAuth && !session.user) {
    return { name: 'login', replace: true }
  }
  if (to.name === 'login' && session.user) return { name: 'dashboard', replace: true }
})

router.afterEach((to, _from, failure) => {
  if (!failure) document.title = `${to.meta.title} · Weblog`
})

export default router
