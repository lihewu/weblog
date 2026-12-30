<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import Icon from '@/components/journal/JournalIcon.vue'
import AppearancePanel from '@/components/journal/AppearancePanel.vue'
import SearchPanel from '@/components/journal/SearchPanel.vue'
import { landscapes } from '@/journal/pictures'
import { useAppearance } from '@/stores/appearance'
import '@/assets/journal.css'

const route = useRoute()
const appearance = useAppearance()
const links = [
  { to: '/', name: 'home', icon: 'home', label: '首页' },
  { to: '/articles', name: 'articles', icon: 'book', label: '文章' },
  { to: '/archives', name: 'archives', icon: 'archive', label: '归档' },
  { to: '/about', name: 'about', icon: 'user', label: '关于' },
] as const
const search = ref<InstanceType<typeof SearchPanel>>()
const options = ref<InstanceType<typeof AppearancePanel>>()
const menu = ref(false)
const isHome = computed(() => route.name === 'home')
const plain = computed(() => route.name === 'article' && appearance.settings.reading === 'plain')
const wallpaper = ref('')
const cssVars = computed(() => ({
  '--card-opacity': 1 - appearance.settings.transparency / 100,
  '--bg-blur': `${appearance.settings.blur}px`,
}))

// 新图解码完成后才开始过渡，快速切换时忽略过期的加载结果。
watch(() => plain.value ? '' : landscapes[appearance.wallpaper].url, (url, _, onCleanup) => {
  if (!url || !wallpaper.value) {
    wallpaper.value = url
    return
  }
  const image = new Image()
  image.src = url
  let current = true
  onCleanup(() => { current = false })
  image.decode().then(() => {
    if (current) wallpaper.value = url
  }).catch(() => {
    if (current) wallpaper.value = ''
  })
}, { immediate: true })

function openSearch() {
  menu.value = false
  options.value?.close()
  search.value?.open()
}

function keydown(event: KeyboardEvent) {
  if (event.key === 'Escape') menu.value = false
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k' && !event.isComposing) {
    event.preventDefault()
    if (!event.repeat) openSearch()
  }
}

watch(() => route.fullPath, () => {
  menu.value = false
  search.value?.close()
  options.value?.close()
})
onMounted(() => window.addEventListener('keydown', keydown))
onUnmounted(() => window.removeEventListener('keydown', keydown))
</script>

<template>
  <div class="journal" :class="{ 'on-home': isHome, 'is-plain': plain }"
       :data-theme="appearance.settings.theme" :data-accent="appearance.settings.accent"
       :style="cssVars" @click="menu = false">
    <a href="#main" class="skip-link">跳到正文</a>
    <div v-if="!plain" class="landscape" aria-hidden="true">
      <Transition name="dissolve">
        <img v-if="wallpaper" :key="wallpaper" :src="wallpaper" alt="" fetchpriority="high">
      </Transition>
    </div>
    <header class="nav-bar wrap glass">
      <RouterLink class="identity" to="/">
        <img src="@/assets/journal/avatar.webp" alt="" width="42" height="42">
        Weblog
      </RouterLink>
      <nav id="navigation" aria-label="主导航" :class="{ expanded: menu }">
        <RouterLink v-for="link in links" :key="link.to" :to="link.to"
                    :class="{ current: route.name === link.name || (route.name === 'article' && link.name === 'articles') }">
          <Icon :name="link.icon" />{{ link.label }}
        </RouterLink>
      </nav>
      <div class="nav-tools">
        <button class="search-trigger icon-button" aria-label="搜索文章" aria-keyshortcuts="Control+k Meta+k"
                aria-haspopup="dialog" @click="openSearch">
          <Icon name="search" /><span>搜索</span><kbd>Ctrl K</kbd>
        </button>
        <button class="icon-button" :aria-label="appearance.dark ? '切换到亮色' : '切换到深夜'"
                :title="appearance.dark ? '切换到亮色' : '切换到深夜'" @click="appearance.toggleDark">
          <Icon :name="appearance.dark ? 'sun' : 'moon'" />
        </button>
        <button class="icon-button" aria-label="外观设置" title="外观设置" aria-haspopup="dialog" @click="options?.open()">
          <Icon name="palette" />
        </button>
        <button class="icon-button menu-toggle" :aria-expanded="menu" aria-label="展开或收起导航"
                aria-controls="navigation" @click.stop="menu = !menu">
          <Icon :name="menu ? 'close' : 'menu'" />
        </button>
      </div>
    </header>
    <main id="main" class="wrap" tabindex="-1">
      <RouterView />
    </main>
    <footer class="wrap journal-footer">
      <span>© {{ new Date().getFullYear() }} 黎鹤舞</span>
      <a href="https://github.com/lihewu/weblog" target="_blank" rel="noopener noreferrer">
        <Icon name="github" /> Weblog 源码
      </a>
    </footer>
    <SearchPanel ref="search" />
    <AppearancePanel ref="options" />
  </div>
</template>
