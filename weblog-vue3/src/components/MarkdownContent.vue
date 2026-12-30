<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { renderMarkdown } from '@/writing/markdown'

const props = defineProps<{ source: string; preview?: boolean }>()
const emit = defineEmits<{ outline: [headings: string[]] }>()
const root = ref<HTMLElement>()
const failed = ref(false)
let timer: number | undefined
const feedback = ref('')

function render() {
  if (!root.value) return
  failed.value = false
  feedback.value = ''
  try {
    const fragment = renderMarkdown(props.source)
    const headings = [...fragment.querySelectorAll('h1, h2, h3')].map((el, i) => {
      el.id = (props.preview ? 'preview-' : 'part-') + i
      return el.textContent || '章节 ' + (i + 1)
    })
    for (const pre of fragment.querySelectorAll('pre')) {
      const wrap = document.createElement('div')
      wrap.className = 'md-code'
      const copy = document.createElement('button')
      copy.type = 'button'
      copy.textContent = '复制'
      copy.addEventListener('click', () => copyCode(pre.textContent ?? ''))
      pre.tabIndex = 0
      pre.replaceWith(wrap)
      wrap.append(copy, pre)
    }
    root.value.replaceChildren(fragment)
    emit('outline', headings)
  } catch {
    // 渲染组件异常时保留可读的原始文本，绝不回退到未经净化的 HTML。
    root.value.textContent = props.source
    failed.value = true
    emit('outline', [])
  }
}

async function copyCode(code: string) {
  try {
    await navigator.clipboard.writeText(code.replace(/\n$/, ''))
    feedback.value = '代码已复制'
  } catch {
    feedback.value = '请选中代码手动复制'
  }
  clearTimeout(timer)
  timer = window.setTimeout(() => { feedback.value = '' }, 2200)
}

onMounted(render)
watch(() => props.source, render, { flush: 'post' })
onBeforeUnmount(() => clearTimeout(timer))
</script>

<template>
  <div class="md-content">
    <p v-if="failed" role="alert">排版失败，当前显示原文。</p>
    <div ref="root" :class="{ 'md-fallback': failed }" />
    <span v-if="feedback" class="md-feedback" role="status">{{ feedback }}</span>
  </div>
</template>

<style>
.md-content { min-width: 0; overflow-wrap: anywhere; line-height: 1.9; }
.md-content :is(h1, h2, h3, h4, h5, h6) { color: inherit; margin: 1.55em 0 .55em; line-height: 1.5; scroll-margin-top: 108px; }
.md-content h1 { font-size: 1.6em; }
.md-content h2 { font-size: 1.38em; }
.md-content h3 { font-size: 1.15em; }
.md-content :is(p, ul, ol, blockquote, table) { margin: 1em 0; }
.md-content :is(ul, ol) { padding-left: 1.6em; }
.md-content ul { list-style: disc; }
.md-content ol { list-style: decimal; }
.md-content blockquote { border-left: 3px solid var(--accent, #3262e5); background: var(--tint, #eff5ff); padding: .25em 1em; }
.md-content hr { height: 1px; border: 0; background: var(--line, #dae4f0); margin: 2em 0; }
.md-content a { color: var(--accent, #3262e5); text-decoration: underline; text-underline-offset: 4px; }
.md-content table { display: block; max-width: 100%; border-collapse: collapse; overflow-x: auto; }
.md-content :is(td, th) { border: 1px solid var(--line, #dae4f0); padding: .4em .8em; vertical-align: top; }
.md-content th { background: var(--tint, #eff5ff); text-align: left; }
.md-content :not(pre) > code { padding: .12em .35em; background: var(--tint, #edf3fc); border-radius: .3em; font-size: .9em; }
.md-content .md-code { position: relative; background: #192a3a; color: #e7f8ff; margin: 20px 0; border-radius: 14px; overflow: hidden; }
.md-content .md-code pre { margin: 0; padding: 43px 20px 21px; overflow: auto; font: 14px/1.8 Consolas, monospace; }
.md-content .md-code button { position: absolute; top: 7px; right: 12px; padding: 4px 9px; font-size: 13px; cursor: pointer; color: #addad7; border: 0; background: transparent; }
.md-content .md-code button:hover { color: white; }
.md-feedback { position: sticky; bottom: 20px; padding: 6px 14px; background: #192a3a; color: white; border-radius: 10px; font-size: 14px; }
.md-fallback { white-space: pre-wrap; }
</style>
