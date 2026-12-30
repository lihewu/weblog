<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { ElButton } from 'element-plus'
import { catalog, createTopic, updateTopic, type Catalog, type ManagedTopic, type TopicKind } from '@/api/topics'
import WorkError from '@/components/admin/WorkError.vue'

const kind = ref<TopicKind>('CATEGORY')
const data = ref<Catalog>()
const target = ref<ManagedTopic>()
const name = ref('')
const field = ref<HTMLInputElement>()
const error = ref<unknown>()
const notice = ref('')
const busy = ref(false)
const label = computed(() => kind.value === 'CATEGORY' ? '分类' : '标签')
const topics = computed(() => kind.value === 'CATEGORY' ? data.value?.categories : data.value?.tags)

function edit(item?: ManagedTopic) {
  target.value = item
  name.value = item?.name ?? ''
  error.value = undefined
  notice.value = ''
  if (item) nextTick(() => field.value?.select())
}

function changeTab(value: TopicKind) {
  if (kind.value === value || busy.value || !data.value) return
  kind.value = value
  edit()
}

async function refresh(write?: () => Promise<null>, message = '') {
  if (busy.value) return
  busy.value = true
  error.value = undefined
  notice.value = ''
  try {
    if (write) {
      await write()
      data.value = undefined
    }
    edit()
    notice.value = message
    data.value = await catalog()
  } catch (failure) {
    error.value = failure
  } finally {
    busy.value = false
  }
}

function save() {
  const value = name.value.trim()
  if (!value || !data.value || busy.value) return
  const item = target.value
  if (item && item.count && !window.confirm('改名后，关联文章将同步显示新名称。确认更改吗？')) return
  if (item) void refresh(() => updateTopic(kind.value, item, value, item.enabled), label.value + '已改名。')
  else void refresh(() => createTopic(kind.value, value), label.value + '已创建。')
}

function toggle(item: ManagedTopic) {
  if (busy.value || item.count) return
  void refresh(() => updateTopic(kind.value, item, item.name, !item.enabled),
    label.value + (item.enabled ? '已停用，可随时恢复。' : '已恢复。'))
}

onMounted(() => refresh())
</script>

<template>
  <section class="work-container topic-manager">
    <header class="work-heading">
      <h1>分类与标签</h1>
      <div class="work-tabs" role="group" aria-label="管理类型">
        <button :disabled="busy || !data" :aria-pressed="kind === 'CATEGORY'" @click="changeTab('CATEGORY')">分类</button>
        <button :disabled="busy || !data" :aria-pressed="kind === 'TAG'" @click="changeTab('TAG')">标签</button>
      </div>
    </header>
    <div class="topic-grid">
      <section class="work-card topic-form">
        <h2>{{ target ? '修改' : '新建' }}{{ label }}</h2>
        <form @submit.prevent="save">
          <label for="topic-name">{{ label }}名称</label>
          <input id="topic-name" ref="field" v-model="name" maxlength="40" required :readonly="busy"
                 :placeholder="kind === 'CATEGORY' ? '例如：旅行随笔' : '例如：Java'">
          <div>
            <ElButton v-if="target" :disabled="busy" @click="edit()">取消</ElButton>
            <ElButton type="primary" native-type="submit" :disabled="!data || !name.trim() || busy || name.trim() === target?.name">
              {{ target ? '保存修改' : '新建' + label }}
            </ElButton>
          </div>
        </form>
        <WorkError :error="error"><button @click="refresh()">刷新列表</button></WorkError>
        <p v-if="notice" class="work-message success" role="status">{{ notice }}</p>
        <p>每篇文章可选择一个分类和最多 10 个标签。前台只展示已发布文章使用的项目。</p>
      </section>
      <section class="work-card">
        <header class="work-card-head">
          <h2>{{ label }}列表</h2>
          <span v-if="topics">共 {{ topics.length }} 项</span>
        </header>
        <p v-if="busy" role="status" class="work-empty">正在处理…</p>
        <ul v-else-if="topics?.length" class="topic-list">
          <li v-for="item in topics" :key="item.id">
            <div>
              <strong>{{ item.name }}</strong>
              <small>{{ item.enabled ? item.count + ' 篇文章' : '已停用' }}</small>
            </div>
            <button :disabled="busy" @click="edit(item)">改名</button>
            <button :disabled="busy || item.count > 0 || !!target" :title="item.count ? '请先解除文章关联' : ''"
                    @click="toggle(item)">{{ item.enabled ? '停用' : '恢复' }}</button>
          </li>
        </ul>
        <p v-else-if="!error" class="work-empty">暂无{{ label }}。</p>
        <p class="topic-help">篇数包含草稿。解除全部文章关联后才可停用。</p>
      </section>
    </div>
  </section>
</template>

<style scoped>
.topic-grid { display: grid; grid-template-columns: minmax(245px, 34%) minmax(0, 1fr); align-items: start; gap: 24px; }
.topic-form { padding: 24px; }
.topic-form form { display: grid; gap: 9px; margin: 20px 0; }
.topic-form input { width: 100%; min-width: 0; padding: 10px; border-radius: 8px; border: 1px solid #cad6e9; }
.topic-form form div { display: flex; gap: 10px; margin-top: 8px; }
.topic-form p:not(.work-message), .topic-help, .topic-list small, .work-card-head span { color: var(--wk-muted); font-size: 13px; }
.topic-list { list-style: none; padding: 0; }
.topic-list li { padding: 12px 24px; border-top: 1px solid var(--wk-line); display: flex; align-items: center; gap: 19px; }
.topic-list li > div { flex: 1; min-width: 0; overflow-wrap: anywhere; }
.topic-list small { display: block; }
.topic-list button { color: var(--blue); min-height: 38px; }
.topic-list button:disabled { color: var(--wk-text); }
.topic-help { padding: 15px 24px; border-top: 1px solid var(--wk-line); }
@media (max-width: 900px) { .topic-grid { grid-template-columns: minmax(0, 1fr); gap: 16px; } }
</style>
