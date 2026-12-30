<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { postLink, posts, readingMinutes } from '@/journal/posts'
import { covers } from '@/journal/pictures'
import Icon from '@/components/journal/JournalIcon.vue'
import NotFoundView from './NotFoundView.vue'

const route = useRoute()
const index = computed(() => posts.findIndex(post => post.slug === route.params.slug))
const post = computed(() => posts[index.value])
const newer = computed(() => posts[index.value - 1])
const older = computed(() => posts[index.value + 1])
const current = ref(0)
const copyNotice = ref('')
const article = ref<HTMLElement>()
let resetNotice: number
let frame = 0

watch(post, value => {
  document.title = `${value?.title ?? '文章未找到'} · Weblog`
  current.value = 0
  copyNotice.value = ''
}, { immediate: true })

function updateOutline() {
  if (frame) return
  frame = requestAnimationFrame(() => {
    frame = 0
    const headings = article.value?.querySelectorAll('section h2')
    if (!headings?.length) return
    const atBottom = window.scrollY > 0 && window.scrollY + innerHeight >= document.documentElement.scrollHeight - 2
    let active = 0
    headings.forEach((heading, i) => {
      if (heading.getBoundingClientRect().top <= 132) active = i
    })
    current.value = atBottom ? headings.length - 1 : active
  })
}

async function copy(code: string) {
  try {
    await navigator.clipboard.writeText(code)
    copyNotice.value = '代码已复制'
  } catch {
    copyNotice.value = '请选中代码手动复制'
  }
  clearTimeout(resetNotice)
  resetNotice = window.setTimeout(() => { copyNotice.value = '' }, 2400)
}

onMounted(() => {
  updateOutline()
  window.addEventListener('scroll', updateOutline, { passive: true })
  window.addEventListener('resize', updateOutline)
})
onUnmounted(() => {
  cancelAnimationFrame(frame)
  clearTimeout(resetNotice)
  window.removeEventListener('scroll', updateOutline)
  window.removeEventListener('resize', updateOutline)
})
</script>

<template>
  <NotFoundView v-if="!post" />
  <div v-else class="columns reader">
    <article ref="article" class="glass prose">
      <RouterLink :to="{ name: 'articles', query: { category: post.category } }" class="category">{{ post.category }}</RouterLink>
      <h1>{{ post.title }}</h1>
      <div class="meta">
        <span>黎鹤舞</span><time :datetime="post.date"><Icon name="calendar" />{{ post.date }}</time>
        <span><Icon name="time" />约 {{ readingMinutes(post) }} 分钟</span>
      </div>
      <p class="lede">{{ post.summary }}</p>
      <section v-for="(section, i) in post.sections" :key="section.title">
        <h2 :id="'part-' + i">{{ section.title }}</h2>
        <p v-for="paragraph in section.paragraphs" :key="paragraph">{{ paragraph }}</p>
        <div v-if="section.code" class="snippet">
          <button @click="copy(section.code)"><Icon name="copy" />复制</button>
          <pre tabindex="0"><code>{{ section.code }}</code></pre>
          <span role="status">{{ copyNotice }}</span>
        </div>
      </section>
      <div class="tag-cloud">
        <RouterLink v-for="tag in post.tags" :key="tag" :to="{ name: 'articles', query: { tag } }"># {{ tag }}</RouterLink>
      </div>
      <nav class="adjacent" aria-label="相邻文章">
        <RouterLink v-if="newer" :to="postLink(newer)"><small>上一篇</small>{{ newer.title }}</RouterLink>
        <RouterLink v-if="older" :to="postLink(older)"><small>下一篇</small>{{ older.title }}</RouterLink>
      </nav>
    </article>
    <aside class="glass outline">
      <img :src="covers[post.cover]" alt="">
      <nav aria-label="文章目录">
        <h2><Icon name="list" />文章目录</h2>
        <RouterLink v-for="(section, i) in post.sections" :key="section.title"
                    :to="{ hash: '#part-' + i }" :aria-current="i === current ? 'location' : undefined">
          {{ section.title }}
        </RouterLink>
      </nav>
      <RouterLink class="back-top" :to="postLink(post)"><Icon name="up" />返回顶部</RouterLink>
    </aside>
  </div>
</template>
