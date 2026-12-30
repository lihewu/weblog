<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { catalog, type Catalog } from '@/api/topics'
import type { Selection } from '@/writing/article'
import WorkError from './WorkError.vue'

const selection = defineModel<Selection>({ required: true })
defineProps<{ disabled: boolean }>()
const data = ref<Catalog>()
const loading = ref(true)
const error = ref<unknown>()
const categories = computed(() => data.value?.categories.filter(x => x.enabled) ?? [])
const tags = computed(() => data.value?.tags.filter(x => x.enabled) ?? [])
const unavailable = computed(() => data.value && (
  (selection.value.categoryId && !categories.value.some(c => c.id === selection.value.categoryId))
  || selection.value.tagIds.some(id => !tags.value.some(t => t.id === id))
))

async function load() {
  loading.value = true
  error.value = undefined
  try {
    data.value = await catalog()
  } catch (failure) {
    error.value = failure
  } finally {
    loading.value = false
  }
}

function removeDisabled() {
  selection.value = {
    categoryId: categories.value.some(c => c.id === selection.value.categoryId) ? selection.value.categoryId : null,
    tagIds: selection.value.tagIds.filter(id => tags.value.some(t => t.id === id)),
  }
}

onMounted(load)
</script>

<template>
  <div class="choose-topics">
    <p v-if="loading" role="status">正在读取分类标签…</p>
    <WorkError v-else-if="error" :error="error"><button @click="load">重试</button></WorkError>
    <template v-else-if="data">
      <label class="work-field">
        <span>分类</span>
        <select v-model="selection.categoryId" :disabled="disabled" aria-label="分类">
          <option :value="null">未分类</option>
          <option v-for="item in categories" :key="item.id" :value="item.id">{{ item.name }}</option>
        </select>
      </label>
      <fieldset :disabled="disabled">
        <legend>标签 <small>{{ selection.tagIds.length }} / 10</small></legend>
        <div class="topic-options">
          <label v-for="item in tags" :key="item.id">
            <input v-model="selection.tagIds" type="checkbox" :value="item.id"
                   :disabled="selection.tagIds.length >= 10 && !selection.tagIds.includes(item.id)">
            <span>{{ item.name }}</span>
          </label>
          <span v-if="!tags.length">暂无标签</span>
        </div>
      </fieldset>
      <div class="topic-reload">
        <a href="/admin/topics" target="_blank" rel="noopener">管理分类与标签</a>
        <button type="button" :disabled="disabled" @click="load">刷新选项</button>
      </div>
      <p v-if="unavailable" role="alert">已选内容中有停用项。<button @click="removeDisabled">移除停用项</button></p>
    </template>
  </div>
</template>

<style scoped>
.choose-topics { border-top: 1px solid var(--wk-line); padding: 14px 0; display: grid; grid-template-columns: minmax(135px, 23%) minmax(0, 1fr); gap: 10px 24px; align-items: start; }
.choose-topics select { width: 100%; padding: 8px; font: inherit; color: var(--wk-ink); border: 1px solid #d8e1ee; background: #fbfcfe; border-radius: 8px; }
.choose-topics fieldset { min-width: 0; border: none; padding: 0; margin: 0; }
.choose-topics legend { font-size: 13px; color: var(--wk-text); padding: 0 0 5px; font-weight: 600; }
.choose-topics small { color: var(--wk-muted); font-weight: 400; }
.topic-options { display: flex; align-items: center; flex-wrap: wrap; gap: 6px; max-height: 106px; overflow: auto; padding: 3px; }
.topic-options label { position: relative; max-width: 100%; }
.topic-options input { position: absolute; opacity: 0; margin: 0; width: 100%; height: 100%; cursor: pointer; }
.topic-options label span { display: block; padding: 4px 10px; border-radius: 8px; background: #f4f6fa; border: 1px solid transparent; color: var(--wk-text); font-size: 13px; overflow-wrap: anywhere; }
.topic-options input:focus-visible + span { outline: 2px solid #88acff; }
.topic-options input:disabled + span { opacity: .6; }
.topic-options input:checked + span { color: #1945bc; background: var(--wk-wash); border-color: #7da2f2; }
.topic-reload, .choose-topics p { grid-column: 1 / -1; color: var(--wk-muted); font-size: 12px; }
.topic-reload button { margin-left: 16px; text-decoration: underline; }
@media (max-width: 720px) { .choose-topics { grid-template-columns: minmax(0, 1fr); } }
</style>
