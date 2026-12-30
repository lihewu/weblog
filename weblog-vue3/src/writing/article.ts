export type ArticleStatus = 'DRAFT' | 'PUBLISHED'
export type Cover = 'desk' | 'train' | 'cabin'

export interface Selection {
  categoryId: string | null
  tagIds: string[]
}

export interface ArticleForm {
  topics: Selection
  title: string
  slug: string
  summary: string
  markdown: string
  cover: Cover
}

export interface ArticleRow {
  id: string
  title: string
  slug: string
  status: ArticleStatus
  version: number
  updatedAt: string
  publishedAt: string | null
}

export interface ArticleDetail extends ArticleForm, ArticleRow {
  createdAt: string
}

export interface Page<T> {
  items: T[]
  total: number
  page: number
  size: number
}

export function editFields(article?: ArticleForm): ArticleForm {
  if (!article) return { title: '', slug: '', summary: '', markdown: '', cover: 'desk', topics: { categoryId: null, tagIds: [] } }
  const { title, slug, summary, markdown, cover } = article
  return {
    title, slug, summary, markdown, cover,
    topics: { categoryId: article.topics.categoryId, tagIds: [...article.topics.tagIds] },
  }
}

export function suggestSlug(title: string) {
  const words = title.normalize('NFKC').toLowerCase().replace(/[^a-z0-9]+/g, '-')
    .slice(0, 105).replace(/^-|-$/g, '')
  const suffix = crypto.randomUUID().slice(0, 8)
  return (words || 'post') + '-' + suffix
}

export function validate(form: ArticleForm, publishing: boolean) {
  if (!form.title.trim() || form.title.length > 160) return '请填写 1～160 个字符的标题。'
  if (form.slug.length > 120 || !/^[a-z0-9]+(-[a-z0-9]+)*$/.test(form.slug)) {
    return '文章地址限 120 位小写字母、数字和单个短横线，不能以短横线开头或结尾。'
  }
  if (form.topics.tagIds.length > 10) return '每篇文章最多选择 10 个标签。'
  if (form.summary.length > 400) return '摘要不能超过 400 个字符。'
  if (form.markdown.length > 200_000) return '正文不能超过 20 万个字符。'
  if (publishing && !form.markdown.trim()) return '发布前请填写正文。'
  return ''
}

export function readingMinutes(characters: number) {
  return Math.max(1, Math.ceil(characters / 300))
}

export function surround(source: string, start: number, end: number, before: string, after: string, example: string) {
  const text = source.slice(start, end) || example
  const offset = start + before.length
  return {
    value: source.slice(0, start) + before + text + after + source.slice(end),
    start: offset,
    end: offset + text.length,
  }
}
