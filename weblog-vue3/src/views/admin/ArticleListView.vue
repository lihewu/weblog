<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElButton } from 'element-plus'
import { listArticles } from '@/api/articles'
import ArticleRows from '@/components/admin/ArticleRows.vue'
import WorkError from '@/components/admin/WorkError.vue'
import Icon from '@/components/journal/JournalIcon.vue'
import type { ArticleRow, ArticleStatus, Page } from '@/writing/article'

const route = useRoute()
const router = useRouter()
const pageSize = 12
const tabs = [
  { name: '全部', value: undefined },
  { name: '草稿', value: 'DRAFT' },
  { name: '已发布', value: 'PUBLISHED' },
] as const
const status = computed(() => tabs.find(t => t.value === route.query.status)?.value)
const page = computed(() => {
  const n = Number(route.query.page)
  return Number.isInteger(n) && n > 0 && n <= 2147483647 ? n : 1
})
const query = ref('')
const result = ref<Page<ArticleRow>>()
const error = ref<unknown>()
const loading = ref(false)
let sequence = 0

function go(toPage: number, nextStatus?: ArticleStatus) {
  router.push({ name: 'admin-articles', query: {
    q: query.value.trim() || undefined, status: nextStatus, page: toPage > 1 ? String(toPage) : undefined,
  } })
}

async function load() {
  const id = ++sequence
  loading.value = true
  error.value = undefined
  result.value = undefined
  query.value = typeof route.query.q === 'string' ? route.query.q : ''
  try {
    const rows = await listArticles(page.value, pageSize, query.value, status.value)
    if (id === sequence) result.value = rows
  } catch (failure) {
    if (id === sequence) error.value = failure
  } finally {
    if (id === sequence) loading.value = false
  }
}

watch(() => route.fullPath, () => { if (route.name === 'admin-articles') void load() }, { immediate: true })
</script>

<template>
  <section class="work-container">
    <header class="work-heading">
      <h1>文章管理</h1>
      <RouterLink class="write-link" to="/admin/articles/new"><Icon name="quill" />写文章</RouterLink>
    </header>
    <div class="work-card">
      <header class="work-filters">
        <div class="work-tabs" aria-label="筛选状态">
          <button v-for="tab in tabs" :key="tab.name" :aria-pressed="status === tab.value" @click="go(1, tab.value)">
            {{ tab.name }}
          </button>
        </div>
        <form role="search" @submit.prevent="go(1, status)">
          <input v-model="query" maxlength="160" type="search" placeholder="搜索文章标题" aria-label="搜索文章标题">
          <ElButton native-type="submit" :disabled="loading">搜索</ElButton>
        </form>
      </header>
      <p v-if="loading" class="work-empty" role="status">正在读取文章…</p>
      <WorkError v-else-if="error" :error="error"><button @click="load">重试</button></WorkError>
      <template v-else-if="result">
        <ArticleRows v-if="result.items.length" :rows="result.items" />
        <div v-else class="work-empty">
          <p>{{ query || status || page > 1 ? '没有符合条件的文章。' : '这里还没有文章。' }}</p>
          <RouterLink v-if="query || status || page > 1" to="/admin/articles">清除筛选</RouterLink>
          <RouterLink v-else to="/admin/articles/new">新建草稿</RouterLink>
        </div>
        <footer class="work-pagination">
          <span role="status">共 {{ result.total }} 篇</span>
          <ElButton :disabled="page <= 1" @click="go(page - 1, status)">上一页</ElButton>
          <span>第 {{ page }} 页</span>
          <ElButton :disabled="page * pageSize >= result.total" @click="go(page + 1, status)">下一页</ElButton>
        </footer>
      </template>
    </div>
  </section>
</template>
