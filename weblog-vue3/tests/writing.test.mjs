import assert from 'node:assert/strict'
import test from 'node:test'
import { editFields, readingMinutes, suggestSlug, surround, validate } from '../src/writing/article.ts'
import { parseMarkdown, safeHref } from '../src/writing/markdown.ts'

test('只向写入接口传递可编辑的字段，不带发布状态和账号信息', () => {
  const initial = editFields()
  const saved = { ...initial, status: 'PUBLISHED', id: '12', authorId: 1, version: 6 }
  assert.deepEqual(editFields(saved), initial)
  assert.equal(readingMinutes(0), 1)
  assert.equal(readingMinutes(301), 2)
})

test('中文标题有默认地址，大小写及全角字母规范化，长度始终满足后端约束', () => {
  for (const title of ['第一篇文章', 'Ｖｕｅ 3 ＆ TS', ' ✨ ', 'a-'.repeat(120)]) {
    const slug = suggestSlug(title)
    assert.match(slug, /^[a-z0-9]+(-[a-z0-9]+)*$/)
    assert.ok(slug.length <= 120)
  }
  assert.match(suggestSlug('Ｖｕｅ 3'), /^vue-3-/)
})

test('空正文可存草稿，非法地址、超长字段和空白发布会被提示', () => {
  const form = { ...editFields(), title: '标题', slug: 'hello' }
  assert.equal(validate(form, false), '')
  assert.ok(validate(form, true))
  for (const slug of ['', 'A', 'hello-', 'a--b', 'a'.repeat(121)]) assert.ok(validate({ ...form, slug }, false))
  assert.ok(validate({ ...form, title: ' '.repeat(5) }, false))
  assert.ok(validate({ ...form, summary: '中'.repeat(401) }, false))
  assert.equal(validate({ ...form, markdown: '文'.repeat(200000) }, true), '')
  assert.ok(validate({ ...form, markdown: '文'.repeat(200001) }, false))
})

test('工具栏保留选中内容，空选区选中可替换示例', () => {
  assert.deepEqual(surround('一朵花', 1, 3, '**', '**', '正文'), { value: '一**朵花**', start: 3, end: 5 })
  assert.deepEqual(surround('', 0, 0, '## ', '', '标题'), { value: '## 标题', start: 3, end: 5 })
})

test('Markdown 解析保留代码文本，原始 HTML 与图片不生成为可执行的节点', () => {
  const html = parseMarkdown('## 写作\n\n**加粗**\n\n<script>ignored</script>\n\n![示意](https://example.org/pic.png)\n\n```ts\nconst a = 1 < 2\n```')
  assert.match(html, /<h2>写作<\/h2>/)
  assert.match(html, /<strong>加粗<\/strong>/)
  assert.match(html, /1 &lt; 2/)
  assert.doesNotMatch(html, /<(script|img)\b/i)
})

test('只保留站内锚点、站内路径、HTTP(S) 与邮件地址', () => {
  for (const href of ['#part-1', '/articles', 'https://example.org/', 'mailto:sample@example.org']) assert.equal(safeHref(href), true)
  for (const href of ['javascript:void(0)', 'data:text/html,x', '//example.org', '/\\example.org', '\nhttps://example.org']) assert.equal(safeHref(href), false)
})

test('分类和标签编辑与已存版本独立，过多标签会阻止提交', () => {
  const saved = { ...editFields(), title: '标签', slug: 'tag', topics: { categoryId: '1', tagIds: ['7'] } }
  const form = editFields(saved)
  form.topics.categoryId = null
  form.topics.tagIds.push('9')
  assert.deepEqual(saved.topics, { categoryId: '1', tagIds: ['7'] })
  assert.equal(validate(form, false), '')
  form.topics.tagIds = Array.from({ length: 11 }, (_, i) => String(i + 1))
  assert.ok(validate(form, false))
})
