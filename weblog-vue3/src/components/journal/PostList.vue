<script setup lang="ts">
import { postLink, readingMinutes, type Post } from '@/journal/posts'
import { covers } from '@/journal/pictures'
import Icon from './JournalIcon.vue'

defineProps<{ posts: Post[] }>()
</script>

<template>
  <article v-for="post in posts" :key="post.slug" class="post-preview">
    <RouterLink class="post-cover" :to="postLink(post)" tabindex="-1" aria-hidden="true">
      <img :src="covers[post.cover]" alt="" loading="lazy">
    </RouterLink>
    <div class="post-details">
      <div class="meta">
        <RouterLink v-if="post.category" class="category" :to="{ name: 'articles', query: { category: post.category } }">
          {{ post.category }}
        </RouterLink>
        <time :datetime="post.publishedAt.slice(0, 10)"><Icon name="calendar" />{{ post.publishedAt.slice(0, 10) }}</time>
        <span><Icon name="time" />{{ readingMinutes(post) }} 分钟</span>
      </div>
      <h3><RouterLink :to="postLink(post)">{{ post.title }}</RouterLink></h3>
      <p v-if="post.summary">{{ post.summary }}</p>
      <div v-if="post.tags.length" class="tag-row">
        <RouterLink v-for="tag in post.tags" :key="tag" :to="{ name: 'articles', query: { tag } }"># {{ tag }}</RouterLink>
      </div>
    </div>
  </article>
  <div v-if="!posts.length" class="empty" role="status">
    <p>这里还没有文章。</p><RouterLink to="/articles">查看全部文章</RouterLink>
  </div>
</template>
