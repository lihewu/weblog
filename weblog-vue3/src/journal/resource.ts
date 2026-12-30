import { ref, shallowRef, watchEffect } from 'vue'

// 视图变化时终止旧请求；失效响应不能覆盖新结果，也不能保留已下架的正文。
export function useResource<T>(load: (signal: AbortSignal) => Promise<T>) {
  const data = shallowRef<T>()
  const failure = shallowRef<unknown>()
  const loading = ref(true)
  const revision = ref(0)
  watchEffect(onCleanup => {
    void revision.value
    const controller = new AbortController()
    onCleanup(() => controller.abort())
    data.value = undefined
    failure.value = undefined
    loading.value = true
    load(controller.signal)
      .then(value => { if (!controller.signal.aborted) data.value = value })
      .catch(error => { if (!controller.signal.aborted) failure.value = error })
      .finally(() => { if (!controller.signal.aborted) loading.value = false })
  })
  return { data, failure, loading, retry: () => { revision.value++ } }
}
