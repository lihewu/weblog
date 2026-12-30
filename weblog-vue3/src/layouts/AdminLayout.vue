<template>
  <main class="page">
    <aside class="cover" aria-label="Weblog">
      <RouterLink class="brand" to="/" aria-label="返回 Weblog 首页">
        <img src="/weblog.svg" width="40" height="40" alt="">Weblog
      </RouterLink>
      <div class="motto">
        <p>落笔有声，<span>思绪有迹。</span></p>
        <small>记录每一次思考与灵感</small>
      </div>
    </aside>
    <section class="panel">
      <RouterView />
      <footer>© {{ new Date().getFullYear() }} Weblog</footer>
    </section>
  </main>
</template>
