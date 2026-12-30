<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { postLink, searchPosts } from '@/journal/posts'
import Icon from './JournalIcon.vue'

const router = useRouter()
const dialog = ref<HTMLDialogElement>()
const input = ref<HTMLInputElement>()
const query = ref('')
const selected = ref(0)
const results = computed(() => searchPosts(query.value))

function open() {
  if (!dialog.value?.open) {
    query.value = ''
    selected.value = 0
    dialog.value?.showModal()
  }
  input.value?.select()
}

function close() {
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

watch(query, () => { selected.value = 0 })
defineExpose({ open, close })
</script>

<template>
  <dialog ref="dialog" class="journal-modal search-modal" aria-label="搜索文章" @click.self="close">
    <div class="modal-body">
      <div class="search-field">
        <Icon name="search" />
        <input ref="input" v-model="query" type="text" inputmode="search" autofocus autocomplete="off"
               placeholder="搜索文章、分类、标签或正文" aria-label="搜索文章、分类、标签或正文"
               role="combobox" aria-controls="search-results" aria-autocomplete="list" aria-expanded="true"
               :aria-activedescendant="results.length ? 'result-' + selected : undefined"
               @keydown.down.prevent="move(1)" @keydown.up.prevent="move(-1)" @keydown.enter="choose">
        <button class="icon-button" aria-label="关闭搜索" @click="close"><Icon name="close" /></button>
      </div>
      <p class="result-caption" role="status">
        {{ !query.trim() ? '最新文章' : results.length ? `找到 ${results.length} 篇文章` : '没有匹配的文章，换个关键词试试。' }}
      </p>
      <div id="search-results" role="listbox" aria-label="文章列表">
        <RouterLink v-for="(post, i) in results" :id="'result-' + i" :key="post.slug" :to="postLink(post)"
                    role="option" :aria-selected="selected === i" tabindex="-1"
                    @pointermove="selected = i" @click="close">
          <Icon name="book" /><span>{{ post.title }}<small>{{ post.category }} · {{ post.tags.join(' / ') }}</small></span>
          <Icon name="right" />
        </RouterLink>
      </div>
      <div class="search-hints"><span>↑ ↓ 选择</span><span>Enter 打开</span><span>Esc 关闭</span></div>
    </div>
  </dialog>
</template>
