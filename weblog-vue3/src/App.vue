<template>
  <RouterView v-slot="{ Component }">
    <component :is="Component" v-if="Component" />
    <p v-else role="status">正在加载…</p>
  </RouterView>
</template>
