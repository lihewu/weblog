<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElButton } from 'element-plus'
import { logout } from '@/api/admin'
import { ApiError, errorText } from '@/api/request'
import { useSession } from '@/stores/session'

const session = useSession()
const router = useRouter()
const busy = ref(false)
const feedback = ref('')

async function signOut() {
  if (busy.value) return
  busy.value = true
  feedback.value = ''
  try {
    await logout()
  } catch (error) {
    if (!(error instanceof ApiError && error.status === 401)) {
      feedback.value = errorText(error)
      busy.value = false
      return
    }
  }
  session.user = null
  await router.replace({ name: 'login' })
}
</script>

<template>
  <div v-if="session.user" class="content">
    <h1>欢迎，{{ session.user.nickname || session.user.username }}</h1>
    <p class="intro">当前账号　{{ session.user.username }}</p>
    <ElButton class="action" type="primary" :loading="busy" @click="signOut">
      {{ busy ? '正在退出…' : '退出登录' }}
    </ElButton>
    <p class="error feedback" role="alert">{{ feedback }}</p>
  </div>
</template>
