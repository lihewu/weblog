<template>
  <main class="page">
    <aside class="cover" aria-label="Weblog">
      <div class="brand"><img src="/weblog.svg" width="40" height="40" alt="">Weblog</div>
      <div class="motto">
        <p>落笔有声，<span>思绪有迹。</span></p>
        <small>记录每一次思考与灵感</small>
      </div>
    </aside>
    <section class="panel">
      <RouterView v-slot="{ Component }">
        <component :is="Component" v-if="Component" />
        <p v-else role="status">正在加载…</p>
      </RouterView>
      <footer>© {{ new Date().getFullYear() }} Weblog</footer>
    </section>
  </main>
</template>
