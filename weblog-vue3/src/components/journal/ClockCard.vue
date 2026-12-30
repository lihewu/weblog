<script setup lang="ts">
import { computed, ref } from 'vue'
import { monthDays } from '@/journal/calendar'
import Icon from './JournalIcon.vue'

const { now } = defineProps<{ now: Date }>()
const weekdays = ['一', '二', '三', '四', '五', '六', '日']
const browsing = ref<Date>()
const year = computed(() => (browsing.value ?? now).getFullYear())
const month = computed(() => (browsing.value ?? now).getMonth())
const current = computed(() => year.value === now.getFullYear() && month.value === now.getMonth())
const days = computed(() => monthDays(year.value, month.value))
const digits = (value: number) => String(value).padStart(2, '0')

function turn(step: number) {
  browsing.value = new Date(year.value, month.value + step, 1)
  if (current.value) browsing.value = undefined
}
</script>

<template>
  <section class="glass clock-card" aria-label="本地时间与日历">
    <div class="clock-face">
      <time>{{ digits(now.getHours()) }}:{{ digits(now.getMinutes()) }}<small>:{{ digits(now.getSeconds()) }}</small></time>
      <p>{{ now.getMonth() + 1 }} 月 {{ now.getDate() }} 日　星期{{ weekdays[(now.getDay() + 6) % 7] }}</p>
    </div>
    <div class="calendar">
      <div class="calendar-title">
        <h2 aria-live="polite">{{ year }} 年 {{ month + 1 }} 月</h2>
        <button v-if="!current" class="today" @click="browsing = undefined">本月</button>
        <button class="icon-button" aria-label="上个月" @click="turn(-1)"><Icon name="previous" /></button>
        <button class="icon-button" aria-label="下个月" @click="turn(1)"><Icon name="next" /></button>
      </div>
      <div class="days">
        <span v-for="name in weekdays" :key="name" class="weekday">{{ name }}</span>
        <span v-for="(day, index) in days" :key="index"
              :aria-current="current && day === now.getDate() ? 'date' : undefined">{{ day }}</span>
      </div>
    </div>
  </section>
</template>
