<script setup lang="ts">
import Icon from '@/components/journal/JournalIcon.vue'
</script>

<template>
  <article class="glass index-page about-page">
    <img src="@/assets/journal/avatar.webp" alt="" width="96" height="96">
    <h1>你好，我是黎鹤舞</h1>
    <p>我在用 Java 和 Vue 搭建这个博客。遇到值得再想一遍的问题，就把它写下来。从一个接口该返回什么，到网页上的一片天空该怎样入夜，都可以是一篇笔记的起点。</p>
    <p>想按时间翻看，可以从<RouterLink to="/archives">文章归档</RouterLink>开始。也欢迎去 GitHub 看看这个博客是怎么搭起来的。</p>
    <a href="https://github.com/lihewu/weblog" target="_blank" rel="noopener noreferrer">
      <Icon name="github" />lihewu / weblog<Icon name="right" />
    </a>
  </article>
</template>
