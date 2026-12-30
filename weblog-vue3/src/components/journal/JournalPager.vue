<script setup lang="ts">
import { useRoute } from 'vue-router'
const route = useRoute()
defineProps<{ page: number; total: number; size: number }>()
function address(page: number) {
  return { path: route.path, query: { ...route.query, page: page <= 1 ? undefined : page } }
}
</script>

<template>
  <nav v-if="total > size || page > 1" class="journal-pager" aria-label="文章分页">
    <RouterLink v-if="page > 1" :to="address(page - 1)">上一页</RouterLink>
    <span>第 {{ page }} 页</span>
    <RouterLink v-if="page * size < total" :to="address(page + 1)">下一页</RouterLink>
  </nav>
</template>

<style>
.journal-pager { display: flex; align-items: center; justify-content: center; gap: 22px; margin-top: 20px; font-size: 14px; }
.journal .journal-pager a { color: var(--accent); font-weight: 600; padding: 8px; }
</style>
