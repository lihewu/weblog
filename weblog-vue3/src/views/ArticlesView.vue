<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import Icon from '@/components/journal/JournalIcon.vue'
import PostList from '@/components/journal/PostList.vue'
import { categories, filterPosts, tags } from '@/journal/posts'

const route = useRoute()
const category = computed(() => typeof route.query.category === 'string' ? route.query.category : '')
const tag = computed(() => typeof route.query.tag === 'string' ? route.query.tag : '')
const filtered = computed(() => filterPosts(category.value, tag.value))
</script>

<template>
  <section class="glass feed index-page">
    <header class="row-heading">
      <h1><Icon name="book" />全部文章</h1>
      <span role="status">共 {{ filtered.length }} 篇</span>
    </header>
    <div class="filters">
      <div class="choices" aria-label="分类">
        <RouterLink v-for="item in ['', ...categories]" :key="item" :class="{ chosen: item === category }"
                    :aria-current="item === category ? 'true' : undefined"
                    :to="{ name: 'articles', query: { category: item || undefined, tag: tag || undefined } }">
          {{ item || '全部分类' }}
        </RouterLink>
      </div>
      <div class="tag-cloud" aria-label="标签">
        <RouterLink v-for="item in ['', ...tags]" :key="item" :class="{ chosen: item === tag }"
                    :aria-current="item === tag ? 'true' : undefined"
                    :to="{ name: 'articles', query: { category: category || undefined, tag: item || undefined } }">
          {{ item ? '# ' + item : '全部标签' }}
        </RouterLink>
      </div>
    </div>
    <PostList :posts="filtered" />
  </section>
</template>
