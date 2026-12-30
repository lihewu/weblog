<script setup lang="ts">
import { categories, filterPosts, tags } from '@/journal/posts'
import Icon from './JournalIcon.vue'
</script>

<template>
  <section class="glass topics">
    <h2><Icon name="folder" />文章分类</h2>
    <RouterLink v-for="category in categories" :key="category" class="topic-link"
                :to="{ name: 'articles', query: { category } }">
      {{ category }}<span>{{ filterPosts(category).length }}</span>
    </RouterLink>
    <h2><Icon name="tag" />标签</h2>
    <div class="tag-cloud">
      <RouterLink v-for="tag in tags" :key="tag" :to="{ name: 'articles', query: { tag } }"># {{ tag }}</RouterLink>
    </div>
  </section>
</template>
