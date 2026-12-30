import { request } from './request'
import type { Post, Page, Topics, Reading, ArchiveItem } from '@/journal/posts'

export function latest(signal: AbortSignal) {
  return request<Post[]>('/articles/latest?limit=3', { signal })
}

export function publicTopics(signal: AbortSignal) {
  return request<Topics>('/articles/topics', { signal })
}

export function articlePage(signal: AbortSignal, page: number, options: {
  q?: string; category?: string; tag?: string; size?: number
} = {}) {
  const params = new URLSearchParams({ page: String(page), size: String(options.size ?? 12) })
  if (options.q) params.set('q', options.q)
  if (options.category) params.set('category', options.category)
  if (options.tag) params.set('tag', options.tag)
  return request<Page<Post>>('/articles?' + params, { signal })
}

export function readPost(slug: string, signal: AbortSignal) {
  return request<Reading>('/articles/by-slug/' + encodeURIComponent(slug), { signal })
}

export function archive(page: number, signal: AbortSignal) {
  return request<Page<ArchiveItem>>('/articles/archives?page=' + page, { signal })
}
