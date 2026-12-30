<script setup lang="ts">
import { ApiError, errorText } from '@/api/request'

defineProps<{ error: unknown }>()
</script>

<template>
  <p v-if="error" role="alert" class="work-message failure">
    {{ errorText(error) }}
    <a v-if="error instanceof ApiError && error.status === 401"
       href="/admin/login" target="_blank" rel="noopener">在新标签页登录后重试</a>
    <slot />
  </p>
</template>
