<script setup lang="ts">
import type { ArticleRow } from '@/writing/article'
import Icon from '@/components/journal/JournalIcon.vue'

defineProps<{ rows: ArticleRow[] }>()
</script>

<template>
  <ul class="work-rows">
    <li v-for="row in rows" :key="row.id">
      <RouterLink :to="{ name: 'edit-article', params: { id: row.id } }">
        <span class="work-doc"><Icon name="book" /></span>
        <span class="row-copy">
          <strong>{{ row.title }}</strong>
          <small>/articles/{{ row.slug }}</small>
        </span>
        <span class="work-state" :class="{ live: row.status === 'PUBLISHED' }">
          {{ row.status === 'PUBLISHED' ? '已发布' : '草稿' }}
        </span>
        <time :datetime="row.updatedAt.replace(' ', 'T')">{{ row.updatedAt.slice(0, 16) }}</time>
        <span class="edit-link">编辑 <Icon name="next" /></span>
      </RouterLink>
    </li>
  </ul>
</template>
