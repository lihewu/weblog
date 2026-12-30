<script setup lang="ts">
import { errorText } from '@/api/request'
defineProps<{ loading: boolean; failure: unknown }>()
defineEmits<{ retry: [] }>()
</script>

<template>
  <p v-if="loading" class="journal-load" role="status">正在读取…</p>
  <p v-else-if="failure" class="journal-load" role="alert">
    {{ errorText(failure) }} <button type="button" @click="$emit('retry')">重新加载</button>
  </p>
</template>

<style>
.journal .journal-load { padding: 28px 12px; color: var(--soft); text-align: center; }
.journal .journal-load button { color: var(--accent); padding: 6px 10px; font-weight: 600; }
</style>
