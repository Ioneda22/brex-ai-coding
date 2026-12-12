import { request } from './client'
import type { Item, ItemCreateRequest, ItemStatus, ItemUpdateRequest, Page } from './types'

export interface ListItemsParams {
  status?: ItemStatus | null
  page?: number
  size?: number
  signal?: AbortSignal
}

/** GET /api/items — paginated, optionally filtered by status. */
export function listItems({ status, page = 0, size = 10, signal }: ListItemsParams = {}) {
  return request<Page<Item>>('/items', { query: { status, page, size }, signal })
}

/** GET /api/items/{id} */
export function getItem(id: number, signal?: AbortSignal) {
  return request<Item>(`/items/${id}`, { signal })
}

/** POST /api/items */
export function createItem(payload: ItemCreateRequest) {
  return request<Item>('/items', { method: 'POST', body: payload })
}

/** PUT /api/items/{id} */
export function updateItem(id: number, payload: ItemUpdateRequest) {
  return request<Item>(`/items/${id}`, { method: 'PUT', body: payload })
}

/** DELETE /api/items/{id} */
export function deleteItem(id: number) {
  return request<void>(`/items/${id}`, { method: 'DELETE' })
}
