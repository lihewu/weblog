import { post } from './admin'
import { request } from './request'

export type TopicKind = 'CATEGORY' | 'TAG'

export interface ManagedTopic {
  id: string
  name: string
  version: number
  enabled: boolean
  count: number
}

export interface Catalog {
  categories: ManagedTopic[]
  tags: ManagedTopic[]
}

export function catalog() {
  return request<Catalog>('/admin/topics')
}

export function createTopic(kind: TopicKind, name: string) {
  return post<null>('/admin/topics/' + kind, { name })
}

export function updateTopic(kind: TopicKind, item: ManagedTopic, name: string, enabled: boolean) {
  return post<null>('/admin/topics/' + kind + '/' + item.id, { name, enabled, version: item.version })
}
