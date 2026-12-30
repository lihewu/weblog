<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { readingMinutes, surround } from '@/writing/article'
import MarkdownContent from '@/components/MarkdownContent.vue'

const body = defineModel<string>({ required: true })
defineProps<{ disabled: boolean }>()
const input = ref<HTMLTextAreaElement>()
const modes = [
  { id: 'edit', name: '编辑' },
  { id: 'split', name: '分栏' },
  { id: 'preview', name: '预览' },
] as const
const view = ref<'edit' | 'split' | 'preview'>(matchMedia('(max-width: 820px)').matches ? 'edit' : 'split')
const tools = [
  { name: '标题', label: 'H2', before: '## ', after: '', example: '小标题' },
  { name: '加粗', label: 'B', before: '**', after: '**', example: '重点' },
  { name: '斜体', label: 'I', before: '*', after: '*', example: '斜体' },
  { name: '引用', label: '❞', before: '> ', after: '', example: '引用内容' },
  { name: '列表', label: '• ≡', before: '- ', after: '', example: '列表项' },
  { name: '链接', label: '链接', before: '[', after: '](https://)', example: '链接文字' },
  { name: '代码块', label: '</>', before: '```\n', after: '\n```', example: '代码' },
]
const preview = ref(body.value)
const characters = computed(() => Array.from(body.value).length)
let timer: number | undefined
watch(body, text => {
  clearTimeout(timer)
  timer = window.setTimeout(() => { preview.value = text }, 150)
})
onBeforeUnmount(() => clearTimeout(timer))

async function format(tool: typeof tools[number]) {
  const field = input.value
  if (!field) return
  const { selectionStart, selectionEnd } = field
  const block = ['标题', '引用', '列表', '代码块'].includes(tool.name)
  const prefix = block && selectionStart && body.value[selectionStart - 1] !== '\n' ? '\n' : ''
  const result = surround(body.value, selectionStart, selectionEnd, prefix + tool.before, tool.after, tool.example)
  body.value = result.value
  await nextTick()
  field.focus()
  field.setSelectionRange(result.start, result.end)
}
</script>

<template>
  <div class="writing-pad">
    <div class="pad-top">
      <div class="pad-tools" role="group" aria-label="Markdown 格式">
        <button v-for="tool in tools" :key="tool.name" type="button" :title="tool.name" :aria-label="tool.name"
                :disabled="disabled || view === 'preview'" @mousedown.prevent @click="format(tool)">{{ tool.label }}</button>
      </div>
      <div class="work-tabs" role="group" aria-label="编辑器视图">
        <button v-for="mode in modes" :key="mode.id" type="button" :aria-pressed="view === mode.id"
                @click="view = mode.id">{{ mode.name }}</button>
      </div>
    </div>
    <div class="pad-body" :class="view">
      <textarea v-show="view !== 'preview'" ref="input" v-model="body" aria-label="Markdown 正文"
                :readonly="disabled" placeholder="从这里开始写作，支持 Markdown…" spellcheck="false" />
      <section v-show="view !== 'edit'" class="pad-preview" aria-label="正文预览">
        <MarkdownContent v-if="preview && view !== 'edit'" :source="preview" preview />
        <p v-else class="pad-empty">预览会显示在这里。</p>
      </section>
    </div>
    <footer class="pad-bottom">
      <span>Markdown</span>
      <span>{{ characters.toLocaleString('zh-CN') }} 字符 · 约 {{ readingMinutes(characters) }} 分钟</span>
    </footer>
  </div>
</template>
