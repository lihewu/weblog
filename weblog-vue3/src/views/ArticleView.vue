<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { readPost } from '@/api/journal'
import { ApiError } from '@/api/request'
import { postLink, readingMinutes } from '@/journal/posts'
import { useResource } from '@/journal/resource'
import { covers } from '@/journal/pictures'
import Icon from '@/components/journal/JournalIcon.vue'
import MarkdownContent from '@/components/MarkdownContent.vue'
import LoadState from '@/components/journal/LoadState.vue'
import NotFoundView from './NotFoundView.vue'

const route = useRoute()
const slug = computed(() => String(route.params.slug))
const { data, failure, loading, retry } = useResource(signal => readPost(slug.value, signal))
const missing = computed(() => failure.value instanceof ApiError && failure.value.status === 404)
const post = computed(() => data.value?.article)
const current = ref(0)
const outline = ref<string[]>([])
const article = ref<HTMLElement>()
let frame = 0

watch([post, missing, loading], () => {
  if (route.name !== 'article') return
  const title = post.value?.title ?? (missing.value ? '文章未找到' : loading.value ? '阅读文章' : '读取失败')
  document.title = title + ' · Weblog'
  if (!post.value) {
    outline.value = []
    current.value = 0
  }
}, { immediate: true })

function updateOutline() {
  if (frame) return
  frame = requestAnimationFrame(() => {
    frame = 0
    const headings = article.value?.querySelectorAll('[id^="part-"]')
    if (!headings?.length) return
    const atBottom = window.scrollY > 0 && window.scrollY + innerHeight >= document.documentElement.scrollHeight - 2
    let active = 0
    headings.forEach((heading, i) => {
      if (heading.getBoundingClientRect().top <= 132) active = i
    })
    current.value = atBottom ? headings.length - 1 : active
  })
}

async function setOutline(headings: string[]) {
  outline.value = headings
  await nextTick()
  if (/^#part-\d+$/.test(route.hash)) document.getElementById(route.hash.slice(1))?.scrollIntoView()
  updateOutline()
}

onMounted(() => {
  window.addEventListener('scroll', updateOutline, { passive: true })
  window.addEventListener('resize', updateOutline)
})
onUnmounted(() => {
  cancelAnimationFrame(frame)
  window.removeEventListener('scroll', updateOutline)
  window.removeEventListener('resize', updateOutline)
})
</script>

<template>
  <NotFoundView v-if="missing" />
  <section v-else-if="loading || failure" class="glass index-page">
    <LoadState :loading="loading" :failure="failure" @retry="retry" />
  </section>
  <div v-else-if="data && post" class="columns reader">
    <article ref="article" class="glass prose">
      <RouterLink v-if="post.category" :to="{ name: 'articles', query: { category: post.category } }" class="category">{{ post.category }}</RouterLink>
      <h1>{{ post.title }}</h1>
      <div class="meta">
        <span>黎鹤舞</span>
        <time :datetime="post.publishedAt.slice(0, 10)"><Icon name="calendar" />{{ post.publishedAt.slice(0, 10) }}</time>
        <span><Icon name="time" />约 {{ readingMinutes(post) }} 分钟</span>
      </div>
      <p v-if="post.summary" class="lede">{{ post.summary }}</p>
      <MarkdownContent :source="data.markdown" @outline="setOutline" />
      <div v-if="post.tags.length" class="tag-cloud">
        <RouterLink v-for="tag in post.tags" :key="tag" :to="{ name: 'articles', query: { tag } }"># {{ tag }}</RouterLink>
      </div>
      <nav v-if="data.newer || data.older" class="adjacent" aria-label="相邻文章">
        <RouterLink v-if="data.newer" :to="postLink(data.newer)"><small>上一篇</small>{{ data.newer.title }}</RouterLink>
        <RouterLink v-if="data.older" :to="postLink(data.older)"><small>下一篇</small>{{ data.older.title }}</RouterLink>
      </nav>
    </article>
    <aside class="glass outline">
      <img :src="covers[post.cover]" alt="">
      <nav v-if="outline.length" aria-label="文章目录">
        <h2><Icon name="list" />文章目录</h2>
        <RouterLink v-for="(title, i) in outline" :key="i"
                    :to="{ hash: '#part-' + i }" :aria-current="i === current ? 'location' : undefined">
          {{ title }}
        </RouterLink>
      </nav>
      <RouterLink class="back-top" :to="postLink(post)"><Icon name="up" />返回顶部</RouterLink>
    </aside>
  </div>
</template>
