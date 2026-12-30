import { createRouter, createWebHistory } from 'vue-router'
import { useSession } from '@/stores/session'
import { errorText } from '@/api/request'

let loginNotice = ''

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior(to, _from, saved) {
    if (saved) return saved
    if (to.hash && /^#[a-z][\w-]*$/.test(to.hash) && document.getElementById(to.hash.slice(1))) {
      return { el: to.hash, top: 108, behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth' }
    }
    return { top: 0 }
  },
  routes: [
    {
      path: '/',
      component: () => import('@/layouts/JournalLayout.vue'),
      children: [
        {
          path: '', name: 'home', meta: { title: '黎鹤舞的博客' },
          component: () => import('@/views/HomeView.vue'),
        },
        {
          path: 'articles', name: 'articles', meta: { title: '全部文章' },
          component: () => import('@/views/ArticlesView.vue'),
        },
        {
          path: 'articles/:slug', name: 'article', meta: { title: '阅读文章' },
          component: () => import('@/views/ArticleView.vue'),
        },
        {
          path: 'archives', name: 'archives', meta: { title: '归档' },
          component: () => import('@/views/ArchivesView.vue'),
        },
        {
          path: 'about', name: 'about', meta: { title: '关于' },
          component: () => import('@/views/AboutView.vue'),
        },
        {
          path: ':pathMatch(.*)*', name: 'not-found', meta: { title: '页面未找到' },
          component: () => import('@/views/NotFoundView.vue'),
        },
      ],
    },
    {
      path: '/admin/login',
      component: () => import('@/layouts/AdminLayout.vue'),
      children: [
        {
          path: '', name: 'login', meta: { title: '管理员登录' },
          component: () => import('@/views/LoginView.vue'),
          props: () => ({ initialNotice: loginNotice }),
        },
      ],
    },
    {
      path: '/admin',
      component: () => import('@/layouts/WorkspaceLayout.vue'),
      meta: { requiresAuth: true },
      children: [
        { path: '', redirect: { name: 'dashboard' } },
        {
          path: 'dashboard', name: 'dashboard', meta: { title: '管理后台' },
          component: () => import('@/views/DashboardView.vue'),
        },
        {
          path: 'articles', name: 'admin-articles', meta: { title: '文章管理' },
          component: () => import('@/views/admin/ArticleListView.vue'),
        },
        {
          path: 'topics', name: 'admin-topics', meta: { title: '分类与标签' },
          component: () => import('@/views/admin/TopicsView.vue'),
        },
        {
          path: 'articles/new', name: 'new-article', meta: { title: '写文章' },
          component: () => import('@/views/admin/EditorView.vue'),
        },
        {
          path: 'articles/:id([1-9]\\d*)/edit', name: 'edit-article', meta: { title: '编辑文章' },
          component: () => import('@/views/admin/EditorView.vue'),
        },
      ],
    },
  ],
})

router.beforeEach(async (to) => {
  if (!to.meta.requiresAuth && to.name !== 'login') return
  const session = useSession()
  // 守卫刚刚查询过会话，跳转登录页时沿用这次结果。
  if (to.name === 'login' && to.redirectedFrom && (loginNotice || session.user === null)) return
  loginNotice = ''
  try {
    await session.restore(true)
  } catch (error) {
    if (to.meta.requiresAuth) loginNotice = errorText(error)
  }
  if (to.meta.requiresAuth && !session.user) {
    return { name: 'login', replace: true }
  }
  if (to.name === 'login' && session.user) return { name: 'dashboard', replace: true }
})

router.afterEach((to, _from, failure) => {
  if (!failure && to.name !== 'article') document.title = `${to.meta.title} · Weblog`
})

export default router
