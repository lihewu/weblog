<script setup lang="ts">
import { publicTopics } from '@/api/journal'
import { useResource } from '@/journal/resource'
import LoadState from './LoadState.vue'
import Icon from './JournalIcon.vue'

const { data: topics, failure, loading, retry } = useResource(publicTopics)
</script>

<template>
  <section class="glass topics">
    <h2><Icon name="folder" />文章分类</h2>
    <LoadState :loading="loading" :failure="failure" @retry="retry" />
    <template v-if="topics">
      <RouterLink v-for="item in topics.categories" :key="item.name" class="topic-link"
                  :to="{ name: 'articles', query: { category: item.name } }">
        {{ item.name }}<span>{{ item.count }}</span>
      </RouterLink>
      <p v-if="!topics.categories.length">暂无公开分类</p>
      <h2><Icon name="tag" />标签</h2>
      <div class="tag-cloud">
        <RouterLink v-for="tag in topics.tags" :key="tag.name"
                    :to="{ name: 'articles', query: { tag: tag.name } }"># {{ tag.name }}</RouterLink>
        <span v-if="!topics.tags.length">暂无公开标签</span>
      </div>
    </template>
  </section>
</template>
