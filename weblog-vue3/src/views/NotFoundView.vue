<template>
  <section class="glass empty">
    <h1>404</h1>
    <p>找不到这个页面，请检查访问地址。</p>
    <RouterLink to="/">返回首页</RouterLink>
    <RouterLink v-if="$route.path.startsWith('/admin/')" to="/admin">返回管理后台</RouterLink>
  </section>
</template>
