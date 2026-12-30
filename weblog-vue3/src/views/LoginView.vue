<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElButton } from 'element-plus'
import { login } from '@/api/admin'
import { errorText } from '@/api/request'
import { useSession } from '@/stores/session'

const props = defineProps<{ initialNotice: string }>()
const router = useRouter()
const session = useSession()
const username = ref('')
const password = ref('')
const visible = ref(false)
const busy = ref(false)
const submitted = ref(false)
const feedback = ref(props.initialNotice)
const accountField = ref<HTMLInputElement>()
const passwordField = ref<HTMLInputElement>()

async function submit() {
  if (busy.value) return
  submitted.value = true
  feedback.value = ''
  if (!username.value.trim()) return accountField.value?.focus()
  if (!password.value) return passwordField.value?.focus()

  busy.value = true
  try {
    session.user = await login(username.value.trim(), password.value)
    password.value = ''
    // 当前仅开放这一个后台目标，忽略外部传入的跳转地址。
    await router.replace({ name: 'dashboard' })
  } catch (error) {
    feedback.value = errorText(error)
    password.value = ''
    visible.value = false
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <div class="content">
    <h1>欢迎回来</h1>
    <p class="intro">登录你的 Weblog 管理后台</p>

    <form novalidate :aria-busy="busy" @submit.prevent="submit" @input="feedback = ''">
      <div class="field">
        <label for="username">用户名</label>
        <div class="control">
          <svg aria-hidden="true" viewBox="0 0 24 24">
            <circle cx="12" cy="8" r="4"/>
            <path d="M4 21v-1a6 6 0 0 1 6-6h4a6 6 0 0 1 6 6v1"/>
          </svg>
          <input
            id="username" ref="accountField" v-model="username" name="username"
            placeholder="请输入用户名" autocomplete="username" maxlength="48" autocapitalize="none"
            spellcheck="false" required :readonly="busy"
            :aria-invalid="submitted && !username.trim()" aria-describedby="username-error"
          >
        </div>
        <p id="username-error" class="error" aria-live="polite">
          {{ submitted && !username.trim() ? '请输入用户名' : '' }}
        </p>
      </div>

      <div class="field">
        <label for="password">密码</label>
        <div class="control">
          <svg aria-hidden="true" viewBox="0 0 24 24">
            <rect x="4" y="10" width="16" height="11" rx="3"/>
            <path d="M7 10V7a5 5 0 0 1 10 0v3m-5 5v2"/>
          </svg>
          <input
            id="password" ref="passwordField" v-model="password" name="password"
            :type="visible ? 'text' : 'password'" placeholder="请输入密码"
            autocomplete="current-password" required :readonly="busy"
            :aria-invalid="submitted && !password" aria-describedby="password-error"
          >
          <button
            class="eye" type="button" :aria-label="visible ? '隐藏密码' : '显示密码'"
            :aria-pressed="visible" :disabled="busy" @click="visible = !visible"
          >
            <svg aria-hidden="true" viewBox="0 0 24 24">
              <path d="M2 12Q6 5 12 5t10 7q-4 7-10 7T2 12Z"/>
              <circle cx="12" cy="12" r="3"/>
              <path v-if="visible" d="M3 3l18 18"/>
            </svg>
          </button>
        </div>
        <p id="password-error" class="error" aria-live="polite">
          {{ submitted && !password ? '请输入密码' : '' }}
        </p>
      </div>

      <ElButton class="action" type="primary" native-type="submit" :loading="busy">
        {{ busy ? '正在登录…' : '登录' }}
        <svg v-if="!busy" aria-hidden="true" viewBox="0 0 24 24">
          <path d="M4 12h16m-7-7 7 7-7 7"/>
        </svg>
      </ElButton>
      <p class="error feedback" role="alert">{{ feedback }}</p>
    </form>

    <p class="notice">
      <svg aria-hidden="true" viewBox="0 0 24 24">
        <path d="M12 2 3.8 5v6c0 5 3 8.5 8.2 11 5.2-2.5 8.2-6 8.2-11V5Z M8.5 11.5l2.5 2.6 4.5-4.7"/>
      </svg>
      仅限站点管理员访问
    </p>
  </div>
</template>
