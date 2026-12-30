<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import Icon from '@/components/journal/JournalIcon.vue'
import PostList from '@/components/journal/PostList.vue'
import TopicsCard from '@/components/journal/TopicsCard.vue'
import ClockCard from '@/components/journal/ClockCard.vue'
import { greeting } from '@/journal/calendar'
import { landscapes } from '@/journal/pictures'
import { latest } from '@/api/journal'
import { useResource } from '@/journal/resource'
import LoadState from '@/components/journal/LoadState.vue'
import { useAppearance } from '@/stores/appearance'

const appearance = useAppearance()
const { data: posts, loading, failure, retry } = useResource(latest)
const now = ref(new Date())
let timer: number
onMounted(() => { timer = window.setInterval(() => { now.value = new Date() }, 1000) })
onUnmounted(() => window.clearInterval(timer))
</script>

<template>
  <section class="welcome" aria-labelledby="hello">
    <div class="hello-copy">
      <p class="greeting"><Icon :name="now.getHours() >= 18 || now.getHours() < 5 ? 'moon' : 'sun'" />{{ greeting(now.getHours()) }}，欢迎来访</p>
      <h1 id="hello">黎鹤舞的博客<svg viewBox="0 0 159 13" aria-hidden="true">
        <path d="M3 10Q60 -1 155 6Q69 4 3 10" fill="currentColor" stroke="currentColor" stroke-width="3" stroke-linejoin="round" />
      </svg></h1>
      <p class="tagline">写代码，记生活，收集沿途的好风景。</p>
      <div class="quick-links">
        <RouterLink class="start-reading" to="/#latest">开始阅读<Icon name="down" /></RouterLink>
        <a class="social-link" href="https://github.com/lihewu" target="_blank" rel="noopener noreferrer"
           aria-label="黎鹤舞的 GitHub 主页" title="GitHub"><Icon name="github" /></a>
      </div>
    </div>
    <button class="change-scene" aria-label="随机切换壁纸" title="随机切换壁纸" @click="appearance.shuffle">
      <Icon name="image" /><span aria-live="polite">{{ landscapes[appearance.wallpaper].name }}</span>
      <Icon name="shuffle" />
    </button>
  </section>
  <div class="columns">
    <section id="latest" class="glass feed">
      <header class="row-heading">
        <h2><Icon name="quill" />最新文章</h2>
        <RouterLink to="/articles">全部文章<Icon name="right" /></RouterLink>
      </header>
      <LoadState :loading="loading" :failure="failure" @retry="retry" />
      <PostList v-if="posts" :posts="posts" />
    </section>
    <aside class="side-cards" aria-label="日历与文章索引">
      <ClockCard :now="now" />
      <TopicsCard />
    </aside>
  </div>
</template>
