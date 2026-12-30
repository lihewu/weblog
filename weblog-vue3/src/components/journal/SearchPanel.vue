<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, shallowRef, watch } from 'vue'
import { useRouter } from 'vue-router'
import { articlePage } from '@/api/journal'
import { errorText } from '@/api/request'
import { postLink, type Post } from '@/journal/posts'
import Icon from './JournalIcon.vue'

const router = useRouter()
const dialog = ref<HTMLDialogElement>()
const input = ref<HTMLInputElement>()
const query = ref('')
const selected = ref(0)
const results = shallowRef<Post[]>([])
const total = ref(0)
const loading = ref(false)
const feedback = ref('')
const caption = computed(() => {
  if (loading.value) return '正在检索…'
  if (feedback.value) return feedback.value
  if (!total.value) return query.value.trim() ? '没有匹配的文章，换个关键词试试。' : '还没有已发布文章。'
  return !query.value.trim() ? '最新文章' : '找到 ' + total.value + ' 篇文章'
})
let controller: AbortController | undefined
let timer: number | undefined

function cancel() {
  clearTimeout(timer)
  controller?.abort()
}

function search(delay = 200) {
  cancel()
  selected.value = total.value = 0
  results.value = []
  feedback.value = ''
  loading.value = true
  const request = new AbortController()
  controller = request
  timer = window.setTimeout(async () => {
    try {
      const response = await articlePage(request.signal, 1, { q: query.value, size: 20 })
      if (request.signal.aborted) return
      results.value = response.items
      total.value = response.total
    } catch (failure) {
      if (!request.signal.aborted) feedback.value = errorText(failure)
    } finally {
      if (!request.signal.aborted) loading.value = false
    }
  }, delay)
}

function open() {
  if (!dialog.value?.open) {
    query.value = ''
    selected.value = 0
    dialog.value?.showModal()
    search(0)
  }
  input.value?.select()
}

function close() {
  cancel()
  dialog.value?.close()
}

function move(step: number) {
  const count = results.value.length
  if (!count) return
  selected.value = (selected.value + count + step) % count
  nextTick(() => document.getElementById('result-' + selected.value)?.scrollIntoView({ block: 'nearest' }))
}

function choose(event: KeyboardEvent) {
  if (event.isComposing) return
  const post = results.value[selected.value]
  if (post) {
    close()
    router.push(postLink(post))
  }
}

watch(query, () => { if (dialog.value?.open) search() }, { flush: 'sync' })
onBeforeUnmount(cancel)
defineExpose({ open, close })
</script>

<template>
  <dialog ref="dialog" class="journal-modal search-modal" aria-label="搜索文章" @click.self="close" @close="!dialog?.open && cancel()">
    <div class="modal-body">
      <div class="search-field">
        <Icon name="search" />
        <input ref="input" v-model="query" maxlength="160" type="text" inputmode="search" autofocus autocomplete="off"
               placeholder="搜索文章、分类、标签或正文" aria-label="搜索文章、分类、标签或正文"
               role="combobox" aria-controls="search-results" aria-autocomplete="list" aria-expanded="true"
               :aria-activedescendant="results.length ? 'result-' + selected : undefined"
               @keydown.down.prevent="move(1)" @keydown.up.prevent="move(-1)" @keydown.enter="choose">
        <button class="icon-button" aria-label="关闭搜索" @click="close"><Icon name="close" /></button>
      </div>
      <p class="result-caption" role="status">
        {{ caption }}
        <button v-if="feedback" @click="search(0)">重新检索</button>
        <RouterLink v-else-if="total > results.length" :to="{ name: 'articles', query: { q: query.trim() || undefined } }" @click="close">查看全部</RouterLink>
      </p>
      <div id="search-results" role="listbox" aria-label="文章列表">
        <RouterLink v-for="(post, i) in results" :id="'result-' + i" :key="post.slug" :to="postLink(post)"
                    role="option" :aria-selected="selected === i" tabindex="-1"
                    @pointermove="selected = i" @click="close">
          <Icon name="book" /><span>{{ post.title }}<small>{{ [post.category, ...post.tags].filter(Boolean).join(' · ') }}</small></span>
          <Icon name="right" />
        </RouterLink>
      </div>
      <div class="search-hints"><span>↑ ↓ 选择</span><span>Enter 打开</span><span>Esc 关闭</span></div>
    </div>
  </dialog>
</template>
