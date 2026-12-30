import { test } from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { posts } from '../../weblog-springboot/db/legacy/posts.ts'
import { generate, toMarkdown } from '../../weblog-springboot/db/legacy/generate.mjs'
import { archiveGroups, pageNumber, postLink, queryText, readingMinutes } from '../src/journal/posts.ts'

test('版本化导入 SQL 可由历史快照重现，原地址、小节、正文和代码完整保留', () => {
  const sql = readFileSync(new URL('../../weblog-springboot/db/migration/V003__published_posts.sql', import.meta.url), 'utf8')
  assert.equal(generate(), sql.replaceAll('\r\n', '\n'))
  for (const post of posts) {
    assert.equal(postLink(post).params.slug, post.slug)
    assert.ok(sql.includes('posts.ts/' + post.slug))
    const markdown = toMarkdown(post)
    for (const section of post.sections) {
      assert.ok(markdown.includes('## ' + section.title))
      assert.ok(section.paragraphs.every(p => markdown.includes(p)))
      if (section.code) assert.ok(markdown.includes('```\n' + section.code + '\n```'))
    }
  }
})

test('公开列表页码和筛选参数可安全恢复', () => {
  for (const value of [null, undefined, '', '0', '-1', '2.5', 'foo', '2147483648']) assert.equal(pageNumber(value), 1)
  assert.equal(pageNumber('12'), 12)
  assert.equal(queryText(['a', 'b']), '')
  assert.equal(queryText('前端开发'), '前端开发')
  assert.equal(readingMinutes({ characterCount: 620 }), 3)
})

test('真实发布时间按月份归档，同月保持服务端顺序', () => {
  const months = archiveGroups([{ publishedAt: '2026-12-31 23:30:00', slug: 'last' },
    { publishedAt: '2026-12-01 01:20:00', slug: 'first' }, { publishedAt: '2025-12-31 00:00:00', slug: 'old' }])
  assert.deepEqual([...months.keys()], ['2026-12', '2025-12'])
  assert.deepEqual(months.get('2026-12').map(post => post.slug), ['last', 'first'])
  assert.equal(archiveGroups([]).size, 0)
})
