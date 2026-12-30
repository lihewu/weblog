import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { currentAdmin, type Admin } from '@/api/admin'
import { ApiError } from '@/api/request'

export const useSession = defineStore('session', () => {
  // undefined 表示尚未得到服务端结论，只有明确的 401 才按未登录处理。
  const user = ref<Admin | null>()
  const state = computed(() => {
    if (user.value === undefined) return 'pending'
    return user.value ? 'authenticated' : 'anonymous'
  })
  let pending: Promise<void> | undefined

  async function restore(force = false) {
    if (!force && state.value !== 'pending') return
    pending ??= currentAdmin()
      .then((admin) => { user.value = admin })
      .catch((error: unknown) => {
        if (!(error instanceof ApiError && error.status === 401)) {
          user.value = undefined
          throw error
        }
        user.value = null
      })
      .finally(() => { pending = undefined })
    return pending
  }

  return { user, state, restore }
})
