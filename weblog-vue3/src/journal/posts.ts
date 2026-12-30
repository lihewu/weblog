import type { Cover } from '../writing/article.ts'
import { readingMinutes as minutes } from '../writing/article.ts'
export type { Page } from '../writing/article.ts'

export interface PostLink { slug: string; title: string }
export interface ArchiveItem extends PostLink { publishedAt: string }
export interface Post extends ArchiveItem {
  category: string | null
  tags: string[]
  cover: Cover
  summary: string
  characterCount: number
}
export interface Reading {
  article: Post
  markdown: string
  newer: PostLink | null
  older: PostLink | null
}
export interface Topic { name: string; count: number }
export interface Topics { categories: Topic[]; tags: Topic[] }

export function postLink(post: PostLink) {
  return { name: 'article', params: { slug: post.slug } }
}

export function readingMinutes(post: Post) {
  return minutes(post.characterCount)
}

export function queryText(text: unknown) {
  return typeof text === 'string' ? text : ''
}

export function pageNumber(value: unknown) {
  const page = Number(value)
  return Number.isInteger(page) && page > 0 && page <= 2_147_483_647 ? page : 1
}

export function archiveGroups(entries: ArchiveItem[]) {
  const months = new Map<string, ArchiveItem[]>()
  for (const post of entries) {
    const month = post.publishedAt.slice(0, 7)
    const group = months.get(month)
    if (group) group.push(post)
    else months.set(month, [post])
  }
  return months
}
