<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import Icon from '@/components/journal/JournalIcon.vue'
import PostList from '@/components/journal/PostList.vue'
import JournalPager from '@/components/journal/JournalPager.vue'
import LoadState from '@/components/journal/LoadState.vue'
import { pageNumber, queryText } from '@/journal/posts'
import { useResource } from '@/journal/resource'
import { articlePage, publicTopics } from '@/api/journal'

const route = useRoute()
const category = computed(() => queryText(route.query.category))
const tag = computed(() => queryText(route.query.tag))
const q = computed(() => queryText(route.query.q))
const { data: topics, loading: indexLoading, failure: indexError, retry: retryIndex } = useResource(publicTopics)
const { data, failure, loading, retry } = useResource(signal =>
  articlePage(signal, pageNumber(route.query.page), { category: category.value, tag: tag.value, q: q.value }),
)
const categories = computed(() => ['', ...(topics.value?.categories.map(t => t.name) ?? [])])
const tags = computed(() => ['', ...(topics.value?.tags.map(t => t.name) ?? [])])

function filters(nextCategory: string, nextTag: string) {
  return { name: 'articles', query: { category: nextCategory || undefined, tag: nextTag || undefined, q: q.value || undefined } }
}
</script>

<template>
  <section class="glass feed index-page">
    <header class="row-heading">
      <h1><Icon name="book" />全部文章</h1>
      <span v-if="data" role="status">共 {{ data.total }} 篇</span>
    </header>
    <LoadState :loading="indexLoading" :failure="indexError" @retry="retryIndex" />
    <div v-if="topics" class="filters">
      <p v-if="q">搜索“{{ q }}” <RouterLink to="/articles">清除搜索</RouterLink></p>
      <div class="choices" aria-label="分类">
        <RouterLink v-for="item in categories" :key="item" :class="{ chosen: item === category }"
                    :aria-current="item === category ? 'true' : undefined" :to="filters(item, tag)">
          {{ item || '全部分类' }}
        </RouterLink>
      </div>
      <div class="tag-cloud" aria-label="标签">
        <RouterLink v-for="item in tags" :key="item" :class="{ chosen: item === tag }"
                    :aria-current="item === tag ? 'true' : undefined" :to="filters(category, item)">
          {{ item ? '# ' + item : '全部标签' }}
        </RouterLink>
      </div>
    </div>
    <LoadState :loading="loading" :failure="failure" @retry="retry" />
    <template v-if="data">
      <PostList :posts="data.items" />
      <JournalPager :page="data.page" :total="data.total" :size="data.size" />
    </template>
  </section>
</template>
