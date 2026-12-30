<script setup lang="ts">
import Icon from '@/components/journal/JournalIcon.vue'
import { postLink, posts, type Post } from '@/journal/posts'

const months = new Map<string, Post[]>()
for (const post of posts) {
  const month = post.date.slice(0, 7)
  if (!months.has(month)) months.set(month, [])
  months.get(month)?.push(post)
}
</script>

<template>
  <section class="glass index-page archive-page">
    <header class="row-heading">
      <h1><Icon name="archive" />文章归档</h1><span>共 {{ posts.length }} 篇</span>
    </header>
    <section v-for="[month, entries] in months" :key="month">
      <h2>{{ month.replace('-', ' 年 ') }} 月</h2>
      <RouterLink v-for="post in entries" :key="post.slug" :to="postLink(post)">
        <time :datetime="post.date">{{ post.date.slice(5) }}</time>
        <span>{{ post.title }}</span>
        <Icon name="next" />
      </RouterLink>
    </section>
  </section>
</template>
