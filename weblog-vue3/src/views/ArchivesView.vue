<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import Icon from '@/components/journal/JournalIcon.vue'
import LoadState from '@/components/journal/LoadState.vue'
import JournalPager from '@/components/journal/JournalPager.vue'
import { archive } from '@/api/journal'
import { archiveGroups, pageNumber, postLink } from '@/journal/posts'
import { useResource } from '@/journal/resource'

const route = useRoute()
const { data, failure, loading, retry } = useResource(signal => archive(pageNumber(route.query.page), signal))
const months = computed(() => archiveGroups(data.value?.items ?? []))
</script>

<template>
  <section class="glass index-page archive-page">
    <header class="row-heading">
      <h1><Icon name="archive" />文章归档</h1><span v-if="data">共 {{ data.total }} 篇</span>
    </header>
    <LoadState :loading="loading" :failure="failure" @retry="retry" />
    <p v-if="data && !data.items.length" class="empty">这里还没有文章。</p>
    <section v-for="[month, entries] in months" :key="month">
      <h2>{{ month.replace('-', ' 年 ') }} 月</h2>
      <RouterLink v-for="post in entries" :key="post.slug" :to="postLink(post)">
        <time :datetime="post.publishedAt.slice(0, 10)">{{ post.publishedAt.slice(5, 10) }}</time>
        <span>{{ post.title }}</span>
        <Icon name="next" />
      </RouterLink>
    </section>
    <JournalPager v-if="data" :page="data.page" :total="data.total" :size="data.size" />
  </section>
</template>
