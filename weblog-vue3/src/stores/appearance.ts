import { computed, ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { preferences, selectTheme, shuffleWallpaper, type Theme } from '@/journal/preferences'

const storageKey = 'weblog.appearance.v1'

export const useAppearance = defineStore('appearance', () => {
  const settings = ref(preferences())
  const temporary = ref(false)
  try {
    settings.value = preferences(JSON.parse(localStorage.getItem(storageKey) ?? 'null'))
  } catch {
    // 直接使用默认值。下一次修改时再尝试保存，允许覆盖损坏的偏好。
  }
  if (settings.value.randomize) shuffleWallpaper(settings.value, false)
  watch(settings, value => {
    try {
      localStorage.setItem(storageKey, JSON.stringify(value))
      temporary.value = false
    } catch {
      temporary.value = true
    }
  }, { deep: true })

  const dark = computed(() => settings.value.theme === 'night')
  const wallpaper = computed(() => settings.value.wallpaper[settings.value.theme])

  function switchTheme(theme: Theme) {
    selectTheme(settings.value, theme)
  }

  function toggleDark() {
    switchTheme(dark.value ? settings.value.lastLight : 'night')
  }

  function shuffle() {
    shuffleWallpaper(settings.value, true)
  }

  function reset() {
    settings.value = preferences()
  }

  return { settings, temporary, dark, wallpaper, switchTheme, toggleDark, shuffle, reset }
})
