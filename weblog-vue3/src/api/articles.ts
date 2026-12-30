import { post } from './admin'
import { request } from './request'
import type { ArticleDetail, ArticleForm, ArticleRow, ArticleStatus, Page } from '@/writing/article'

const root = '/admin/articles'

export function listArticles(page: number, size: number, q = '', status?: ArticleStatus) {
  const params = new URLSearchParams({ page: String(page), size: String(size), q })
  if (status) params.set('status', status)
  return request<Page<ArticleRow>>(root + '?' + params)
}

export function readArticle(id: string) {
  return request<ArticleDetail>(root + '/' + encodeURIComponent(id))
}

export function saveArticle(form: ArticleForm, current?: ArticleRow) {
  if (!current) return post<ArticleDetail>(root, form)
  return post<ArticleDetail>(root + '/' + current.id, { ...form, version: current.version })
}

export function changeStatus(current: ArticleRow, action: 'publish' | 'withdraw') {
  return post<ArticleDetail>(root + '/' + current.id + '/' + action, { version: current.version })
}
