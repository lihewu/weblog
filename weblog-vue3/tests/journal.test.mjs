import { test } from 'node:test'
import assert from 'node:assert/strict'
import { greeting, monthDays } from '../src/journal/calendar.ts'
import { filterPosts, postLink, posts, readingMinutes, searchPosts } from '../../weblog-springboot/db/legacy/posts.ts'
import { preferences, selectTheme, shuffleWallpaper, wallpapers } from '../src/journal/preferences.ts'

test('历史快照的公开文章按日期倒序，每个地址唯一并且有可阅读的正文', () => {
  assert.ok(posts.length > 0)
  assert.equal(new Set(posts.map(post => post.slug)).size, posts.length)
  for (const [index, post] of posts.entries()) {
    assert.match(post.slug, /^[a-z0-9-]+$/)
    assert.equal(postLink(post).params.slug, post.slug)
    assert.match(post.date, /^\d{4}-\d\d-\d\d$/)
    if (index > 0) assert.ok(posts[index - 1].date >= post.date)
    assert.ok(post.title && post.summary && post.category && post.tags.length)
    assert.ok(post.sections.length && post.sections.every(section => section.title && section.paragraphs.length))
    assert.ok(readingMinutes(post) >= 1)
  }
})

test('全角英文、大小写、前后空格和多个关键词都能用于搜索', () => {
  assert.deepEqual(searchPosts('  '), posts)
  assert.deepEqual(searchPosts('  ＶＵＥ   pinIA  '), searchPosts('Pinia'))
  assert.ok(searchPosts('Pinia').length > 0)
  assert.ok(searchPosts('响应头').some(post => post.slug === 'two-layers-of-errors'))
  assert.deepEqual(searchPosts('无此条目_42<>'), [])
})

test('分类和标签取交集，未知条件不回退到全部文章', () => {
  assert.deepEqual(filterPosts(), posts)
  assert.ok(filterPosts('前端开发', 'Vue 3').length > 0)
  assert.deepEqual(filterPosts('后端开发', 'Vue 3'), [])
  assert.deepEqual(filterPosts('未收录的分类'), [])
})

test('默认值隔离，损坏的主题、壁纸引用与非数值输入不会进入样式', () => {
  assert.deepEqual(preferences(null), preferences())
  const first = preferences()
  first.wallpaper.night = 'stars'
  assert.equal(preferences().wallpaper.night, 'moon')
  const value = preferences({
    theme: 'invalid', lastLight: 'night', wallpaper: { spring: 'moon', night: 'https://invalid.example' },
    accent: 'constructor', transparency: '1px', blur: Number.NaN, reading: 'x', randomize: 'false',
  })
  assert.deepEqual(value, preferences())
  assert.equal(preferences({ transparency: 90 }).transparency, 40)
  assert.equal(preferences({ blur: -2 }).blur, 0)
  assert.equal(preferences({ blur: 55 }).blur, 24)
})

test('手动换图避开当前项，随机范围和亮暗偏好相互独立', () => {
  const value = preferences()
  selectTheme(value, 'autumn')
  selectTheme(value, 'night')
  assert.equal(value.lastLight, 'autumn')
  shuffleWallpaper(value, true)
  assert.equal(value.wallpaper.night, 'stars')
  assert.equal(value.wallpaper.spring, 'sea')
  assert.equal(value.wallpaper.autumn, 'autumn')
  const saved = preferences(JSON.parse(JSON.stringify(value)))
  assert.deepEqual(saved, value)
  selectTheme(saved, saved.lastLight)
  assert.equal(saved.theme, 'autumn')
  for (const theme of Object.keys(wallpapers)) {
    selectTheme(saved, theme)
    shuffleWallpaper(saved, false)
    assert.ok(wallpapers[theme].includes(saved.wallpaper[theme]))
  }
})

test('月历按周一对齐，覆盖平年、闰日、六行月份和跨年', () => {
  assert.equal(monthDays(2024, 0)[0], 1)
  assert.deepEqual(monthDays(2024, 1).slice(0, 4), [null, null, null, 1])
  assert.equal(monthDays(2024, 1).at(-1), 29)
  assert.equal(monthDays(2025, 1).at(-1), 28)
  assert.equal(monthDays(2026, 2).length, 37)
  assert.deepEqual(monthDays(2026, 12), monthDays(2027, 0))
  assert.deepEqual(monthDays(2027, -1), monthDays(2026, 11))
})

test('按本地小时在凌晨、早午、下午和晚间切换问候语', () => {
  assert.deepEqual([0, 5, 11, 14, 18, 23].map(greeting), [
    '夜深了', '早上好', '中午好', '下午好', '晚上好', '晚上好',
  ])
})
