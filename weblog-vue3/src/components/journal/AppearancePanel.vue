<script setup lang="ts">
import { ref } from 'vue'
import { useAppearance } from '@/stores/appearance'
import { accents, themes, wallpapers } from '@/journal/preferences'
import { landscapes } from '@/journal/pictures'
import Icon from './JournalIcon.vue'

const appearance = useAppearance()
const dialog = ref<HTMLDialogElement>()
const active = ref(false)

function open() {
  active.value = true
  dialog.value?.showModal()
}
function close() {
  dialog.value?.close()
}
defineExpose({ open, close })
</script>

<template>
  <dialog ref="dialog" class="journal-modal appearance-modal" aria-labelledby="appearance-heading"
          @click.self="close" @close="active = false">
    <div class="modal-body">
      <header class="row-heading">
        <h2 id="appearance-heading"><Icon name="palette" />外观设置</h2>
        <button class="icon-button" aria-label="关闭外观设置" autofocus @click="close"><Icon name="close" /></button>
      </header>
      <fieldset>
        <legend>主题</legend>
        <div class="choices">
          <button v-for="(label, id) in themes" :key="id" :aria-pressed="appearance.settings.theme === id"
                  @click="appearance.switchTheme(id)">
            <Icon :name="id === 'night' ? 'moon' : 'sun'" />{{ label }}
          </button>
        </div>
      </fieldset>
      <fieldset>
        <legend>点缀色</legend>
        <div class="swatches">
          <button v-for="(label, id) in accents" :key="id" :aria-pressed="appearance.settings.accent === id"
                  :title="label" :aria-label="label" :data-accent="id" @click="appearance.settings.accent = id">
            <Icon v-if="appearance.settings.accent === id" name="check" />
          </button>
        </div>
      </fieldset>
      <fieldset>
        <legend>首页壁纸</legend>
        <div v-if="active" class="choices scenes">
          <button v-for="id in wallpapers[appearance.settings.theme]" :key="id"
                  :aria-pressed="appearance.wallpaper === id"
                  @click="appearance.settings.wallpaper[appearance.settings.theme] = id">
            <img :src="landscapes[id].url" alt="">{{ landscapes[id].name }}
          </button>
        </div>
        <label class="randomize">
          <input v-model="appearance.settings.randomize" type="checkbox">刷新时随机更换壁纸
        </label>
      </fieldset>
      <label class="slider">
        卡片透明度 <span>{{ appearance.settings.transparency }}%</span>
        <input v-model.number="appearance.settings.transparency" type="range" min="0" max="40" aria-label="卡片透明度">
      </label>
      <label class="slider">
        背景模糊度 <span>{{ appearance.settings.blur }} px</span>
        <input v-model.number="appearance.settings.blur" type="range" min="0" max="24" aria-label="背景模糊度">
      </label>
      <fieldset>
        <legend>阅读背景</legend>
        <div class="choices">
          <button :aria-pressed="appearance.settings.reading === 'blur'" @click="appearance.settings.reading = 'blur'">自动虚化</button>
          <button :aria-pressed="appearance.settings.reading === 'plain'" @click="appearance.settings.reading = 'plain'">纯色阅读</button>
        </div>
      </fieldset>
      <div class="row-heading settings-note">
        <span role="status">{{ appearance.temporary ? '浏览器无法保存，仅本次有效' : '仅在当前浏览器生效' }}</span>
        <button @click="appearance.reset"><Icon name="reset" />恢复默认</button>
      </div>
    </div>
  </dialog>
</template>
