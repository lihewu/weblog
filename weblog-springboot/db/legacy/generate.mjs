// 只读取历史快照，向标准输出生成 SQL。已应用的 V003 禁止直接修改。
import { posts } from './posts.ts'

export function toMarkdown(post) {
  return post.sections.map(section => {
    const lines = ['## ' + section.title, ...section.paragraphs]
    if (section.code) lines.push('```\n' + section.code + '\n```')
    return lines.join('\n\n')
  }).join('\n\n')
}

const quote = text => "'" + text.replaceAll('\\', '\\\\').replaceAll("'", "''") + "'"

function addTopic(table, name) {
  return `SET @topic = (SELECT id FROM ${table} WHERE name = ${quote(name)});
INSERT INTO ${table}(name) SELECT ${quote(name)} FROM DUAL WHERE @new_post AND @topic IS NULL;`
}

export function generate() {
  // 时间只精确到日期，逆序插入使同日文章按 ID 倒序后仍与历史页面一致。
  const scripts = [...posts].reverse().map(post => {
    const source = quote('posts.ts/' + post.slug)
    const day = quote(post.date + ' 00:00:00')
    const tags = post.tags.map((tag, order) => `${addTopic('tag', tag)}
INSERT INTO article_tag(article_id, tag_id, sort_order)
SELECT a.id, t.id, ${order} FROM article a JOIN tag t ON t.name = ${quote(tag)}
WHERE @new_post AND a.source_key = ${source};`)
    return `SET @new_post = NOT EXISTS (SELECT 1 FROM article WHERE source_key = ${source});
${addTopic('category', post.category)}
INSERT INTO article(slug, title, summary, markdown, cover, status, category_id, source_key, created_at, updated_at, published_at)
SELECT ${quote(post.slug)}, ${quote(post.title)}, ${quote(post.summary)},
${quote(toMarkdown(post))},
${quote(post.cover)}, 'PUBLISHED', id, ${source}, ${day}, ${day}, ${day}
FROM category WHERE @new_post AND name = ${quote(post.category)};
${tags.join('\n')}`
  })
  return '-- 由 db/legacy/generate.mjs 从原公开文章生成。只导入缺少来源键的文章。\nSTART TRANSACTION;\n\n'
    + scripts.join('\n\n') + '\n\nCOMMIT;\n'
}

if (import.meta.main) process.stdout.write(generate())
