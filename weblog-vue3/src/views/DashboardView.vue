<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { listArticles } from '@/api/articles'
import { useSession } from '@/stores/session'
import type { ArticleRow } from '@/writing/article'
import { greeting } from '@/journal/calendar'
import { covers } from '@/journal/pictures'
import Icon from '@/components/journal/JournalIcon.vue'
import ArticleRows from '@/components/admin/ArticleRows.vue'
import WorkError from '@/components/admin/WorkError.vue'

const session = useSession()
const time = greeting(new Date().getHours())
const recent = ref<ArticleRow[]>([])
const drafts = ref(0)
const published = ref(0)
const loading = ref(true)
const error = ref<unknown>()

async function load() {
  error.value = undefined
  loading.value = true
  try {
    const [all, pending] = await Promise.all([listArticles(1, 6), listArticles(1, 1, '', 'DRAFT')])
    recent.value = all.items
    drafts.value = pending.total
    published.value = all.total - pending.total
  } catch (failure) {
    error.value = failure
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<template>
  <div class="work-container">
    <section class="work-greeting">
      <div>
        <h1>{{ time }}，{{ session.user?.nickname }}</h1>
        <p v-if="!loading && !error">
          <RouterLink to="/admin/articles?status=PUBLISHED">{{ published }} 篇已发布</RouterLink>
          <span>·</span>
          <RouterLink to="/admin/articles?status=DRAFT">{{ drafts }} 篇草稿</RouterLink>
        </p>
        <RouterLink class="write-link" to="/admin/articles/new"><Icon name="quill" />写文章</RouterLink>
      </div>
      <img :src="covers.desk" alt="">
    </section>
    <section class="work-card">
      <header class="work-card-head">
        <h2>最近编辑</h2>
        <RouterLink to="/admin/articles">全部文章 <Icon name="next" /></RouterLink>
      </header>
      <p v-if="loading" role="status" class="work-empty">正在读取文章…</p>
      <WorkError v-else-if="error" :error="error"><button @click="load">重试</button></WorkError>
      <ArticleRows v-else-if="recent.length" :rows="recent" />
      <div v-else class="work-empty">
        <p>还没有文章，先从一份草稿开始吧。</p>
        <RouterLink to="/admin/articles/new">写第一篇文章</RouterLink>
      </div>
    </section>
  </div>
</template>
