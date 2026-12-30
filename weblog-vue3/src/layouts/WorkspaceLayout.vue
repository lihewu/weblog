<script setup lang="ts">
import { provide, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { logout } from '@/api/admin'
import { ApiError } from '@/api/request'
import WorkError from '@/components/admin/WorkError.vue'
import Icon from '@/components/journal/JournalIcon.vue'
import { useSession } from '@/stores/session'
import { editState, mayLeave } from '@/writing/guard'
import '@/assets/workspace.css'

const session = useSession()
const route = useRoute()
const router = useRouter()
const exiting = ref(false)
const error = ref<unknown>()
const editing = reactive({ busy: false, dirty: false })
provide(editState, editing)

async function signOut() {
  if (exiting.value || !mayLeave(editing)) return
  exiting.value = true
  error.value = undefined
  try {
    await logout()
  } catch (failure) {
    if (!(failure instanceof ApiError && failure.status === 401)) {
      error.value = failure
      exiting.value = false
      return
    }
  }
  editing.dirty = false
  session.user = null
  await router.replace({ name: 'login' })
}
</script>

<template>
  <div v-if="session.user" class="workspace" :class="{ writing: route.name === 'edit-article' || route.name === 'new-article' }">
    <aside class="work-sidebar">
      <RouterLink class="work-logo" to="/admin/dashboard"><img src="/weblog.svg" alt="">Weblog</RouterLink>
      <nav aria-label="后台导航">
        <RouterLink to="/admin/dashboard"><Icon name="home" />工作台</RouterLink>
        <RouterLink to="/admin/articles" :class="{ 'router-link-active': route.name === 'edit-article' }">
          <Icon name="list" />文章管理
        </RouterLink>
        <RouterLink to="/admin/topics"><Icon name="tag" />分类与标签</RouterLink>
        <RouterLink to="/admin/articles/new"><Icon name="quill" />写文章</RouterLink>
      </nav>
      <div class="work-account">
        <span class="work-initial">{{ Array.from(session.user.nickname || session.user.username)[0] }}</span>
        <div>
          <strong>{{ session.user.nickname }}</strong>
          <small>{{ session.user.username }}</small>
        </div>
      </div>
    </aside>
    <div class="work-main">
      <header class="work-top">
        <span>创作中心 <Icon name="next" /> {{ route.meta.title }}</span>
        <div>
          <a href="/" target="_blank" rel="noopener">查看博客 <Icon name="right" /></a>
          <button type="button" :disabled="exiting || editing.busy" @click="signOut">退出登录</button>
        </div>
      </header>
      <WorkError :error="error" />
      <main :inert="exiting">
        <RouterView />
      </main>
    </div>
  </div>
</template>
