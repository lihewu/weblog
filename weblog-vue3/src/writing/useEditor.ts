import { computed, inject, onBeforeUnmount, onMounted, ref, watch, watchEffect } from 'vue'
import { onBeforeRouteLeave, onBeforeRouteUpdate, useRoute, useRouter } from 'vue-router'
import { ApiError } from '@/api/request'
import { changeStatus, readArticle, saveArticle } from '@/api/articles'
import { editFields, suggestSlug, validate, type ArticleDetail } from './article'
import { editState, mayLeave } from './guard'

export function useEditor() {
  const route = useRoute()
  const router = useRouter()
  const state = inject(editState)!
  const current = ref<ArticleDetail>()
  const form = ref(editFields())
  const loading = ref(false)
  const busy = ref(false)
  const notice = ref('')
  const error = ref<unknown>()
  const validation = ref('')
  const published = computed(() => current.value?.status === 'PUBLISHED')
  const dirty = computed(() => {
    const saved = editFields(current.value)
    const value = form.value
    return value.title !== saved.title || value.slug !== saved.slug || value.summary !== saved.summary
      || value.markdown !== saved.markdown || value.cover !== saved.cover
      || value.topics.categoryId !== saved.topics.categoryId
      || value.topics.tagIds.join(',') !== saved.topics.tagIds.join(',')
  })
  let sequence = 0
  let internal = false
  watchEffect(() => { state.dirty = dirty.value; state.busy = busy.value })

  function accept(article: ArticleDetail) {
    current.value = article
    form.value = editFields(article)
  }

  async function open() {
    const id = route.params.id
    if (id && id === current.value?.id) return
    const request = ++sequence
    current.value = undefined
    form.value = editFields()
    loading.value = false
    error.value = undefined
    notice.value = validation.value = ''
    if (typeof id !== 'string' || !id) return
    loading.value = true
    try {
      const article = await readArticle(id)
      if (sequence === request) accept(article)
    } catch (failure) {
      if (sequence === request) error.value = failure
    } finally {
      if (sequence === request) loading.value = false
    }
  }

  async function submit(action: 'save' | 'publish' | 'withdraw') {
    if (busy.value || loading.value || (route.params.id && !current.value)) return
    validation.value = notice.value = ''
    error.value = undefined
    if (action === 'withdraw') {
      if (!window.confirm('下架后，访客将无法再通过原链接阅读。文章会保留为草稿。确认下架吗？')) return
    } else {
      if (!form.value.slug && form.value.title.trim()) form.value.slug = suggestSlug(form.value.title)
      validation.value = validate(form.value, published.value || action === 'publish')
      if (validation.value) return
      if (action === 'publish' && !window.confirm('确认发布这篇文章？发布后，访问博客的读者就能看到正文。')) return
    }
    busy.value = true
    const newArticle = !current.value
    try {
      if (action === 'withdraw' && current.value) {
        // 下架只改状态。编辑框中仍未提交的输入应保留供继续写作。
        current.value = await changeStatus(current.value, 'withdraw')
        notice.value = dirty.value ? '已下架，当前修改尚未保存。' : '已下架并保留为草稿。'
      } else {
        if (!current.value || dirty.value) {
          accept(await saveArticle(editFields(form.value), current.value))
        }
        notice.value = published.value ? '已更新文章。' : '草稿已保存。'
        if (action === 'publish' && current.value) {
          accept(await changeStatus(current.value, 'publish'))
          notice.value = '文章已发布。'
        }
      }
    } catch (failure) {
      error.value = failure
    } finally {
      busy.value = false
      // 新建成功但发布失败时，仍要留在已保存的草稿上，避免重试创建第二份。
      if (newArticle && current.value) {
        internal = true
        try { await router.replace({ name: 'edit-article', params: { id: current.value.id } }) }
        finally { internal = false }
      }
    }
  }

  function beforeUnload(event: BeforeUnloadEvent) {
    if (!dirty.value && !busy.value) return
    event.preventDefault()
    event.returnValue = true
  }

  function shortcut(event: KeyboardEvent) {
    if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 's' && !event.isComposing) {
      event.preventDefault()
      if (dirty.value) void submit('save')
    }
  }

  function guard() { return internal || mayLeave(state) }
  onBeforeRouteLeave(guard)
  onBeforeRouteUpdate(guard)
  watch(() => route.params.id, () => {
    if (route.name === 'new-article' || route.name === 'edit-article') void open()
  }, { immediate: true })
  watch(() => form.value.slug, () => {
    if (error.value instanceof ApiError && error.value.code === '12002') error.value = undefined
  })
  watch(form, () => {
    if (dirty.value) notice.value = validation.value = ''
  }, { deep: true })
  onMounted(() => {
    window.addEventListener('beforeunload', beforeUnload)
    window.addEventListener('keydown', shortcut)
  })
  onBeforeUnmount(() => {
    ++sequence
    state.dirty = state.busy = false
    window.removeEventListener('beforeunload', beforeUnload)
    window.removeEventListener('keydown', shortcut)
  })
  return { form, current, loading, busy, notice, error, validation, dirty, published, open, submit }
}
