<script setup lang="ts">
import { useRoute } from 'vue-router'
import { ElButton } from 'element-plus'
import { ApiError } from '@/api/request'
import Icon from '@/components/journal/JournalIcon.vue'
import WorkError from '@/components/admin/WorkError.vue'
import WritingPad from '@/components/admin/WritingPad.vue'
import TopicSelector from '@/components/admin/TopicSelector.vue'
import { covers } from '@/journal/pictures'
import { useEditor } from '@/writing/useEditor'
import '@/assets/editor.css'

const route = useRoute()
const { form, current, loading, busy, notice, error, validation, dirty, published, open, submit } = useEditor()
const coverNames = { desk: '书桌', train: '车站', cabin: '木屋' }
</script>

<template>
  <section class="work-container editor-page">
    <p v-if="loading" role="status" class="work-empty">正在读取文章…</p>
    <WorkError v-else-if="route.params.id && !current" :error="error">
      <button @click="open">重试</button> <RouterLink to="/admin/articles">返回文章管理</RouterLink>
    </WorkError>
    <template v-else>
      <div class="editor-bar">
        <header class="work-heading editor-heading">
          <div class="editor-label">
            <RouterLink to="/admin/articles" aria-label="返回文章管理"><Icon name="previous" /></RouterLink>
            <h1>{{ current ? '编辑文章' : '写文章' }}</h1>
            <span class="work-state" :class="{ live: published }">{{ published ? '已发布' : '草稿' }}</span>
          </div>
          <div class="editor-actions">
            <small role="status">{{ busy ? '正在提交…' : dirty ? '未保存' : current ? '已保存 ' + current.updatedAt.slice(11, 16) : '尚未保存' }}</small>
            <ElButton v-if="published" :disabled="busy" @click="submit('withdraw')">下架</ElButton>
            <ElButton :type="published ? 'primary' : 'default'" :loading="busy" :disabled="!!current && !dirty"
                      title="Ctrl + S" @click="submit('save')">{{ published ? '更新文章' : '保存草稿' }}</ElButton>
            <ElButton v-if="!published" type="primary" :disabled="busy" @click="submit('publish')">发布</ElButton>
          </div>
        </header>
        <p v-if="validation" class="work-message failure" role="alert">{{ validation }}</p>
        <WorkError :error="error">
          <a v-if="error instanceof ApiError && error.code === '12003'" :href="route.path" target="_blank" rel="noopener">打开最新版本</a>
        </WorkError>
        <p v-if="notice" role="status" class="work-message success">{{ notice }}</p>
      </div>
      <div class="work-card editor-card">
        <input v-model="form.title" class="editor-title" placeholder="输入文章标题" aria-label="文章标题" :readonly="busy">
        <div class="editor-metadata">
          <label class="work-field">
            <span>文章地址</span>
            <span class="slug-box">
              <small>/articles/</small>
              <input v-model.trim="form.slug" placeholder="留空将自动生成" aria-label="文章地址" :readonly="busy" spellcheck="false">
            </span>
          </label>
          <fieldset class="cover-picker" :disabled="busy">
            <legend>封面</legend>
            <label v-for="(picture, key) in covers" :key="key" :title="coverNames[key]">
              <input v-model="form.cover" type="radio" name="cover" :value="key" :aria-label="coverNames[key]">
              <img :src="picture" alt="">
            </label>
          </fieldset>
          <label class="work-field summary-field">
            <span>摘要 <small>{{ form.summary.length }} / 400</small></span>
            <textarea v-model="form.summary" aria-label="文章摘要" rows="2" placeholder="用一两句话介绍这篇文章（选填）"
                      :readonly="busy" />
          </label>
        </div>
        <p v-if="current && current.slug !== form.slug" class="work-message failure">更改文章地址后，原有链接将不再可用。</p>
        <TopicSelector v-model="form.topics" :disabled="busy" />
        <WritingPad v-model="form.markdown" :disabled="busy" />
      </div>
    </template>
  </section>
</template>
