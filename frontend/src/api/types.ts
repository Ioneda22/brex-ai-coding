/**
 * TypeScript mirror of the backend DTOs. Keep this file in sync with
 * `backend/src/main/java/com/example/app/item/dto` and `common/PageResponse.java`.
 */

export const ITEM_STATUSES = ['DRAFT', 'ACTIVE', 'ARCHIVED'] as const

export type ItemStatus = (typeof ITEM_STATUSES)[number]

/** Mirrors `ItemResponse`. Timestamps arrive as ISO-8601 strings. */
export interface Item {
  id: number
  name: string
  description: string | null
  status: ItemStatus
  createdAt: string
  updatedAt: string
}

/** Mirrors `ItemCreateRequest`; `status` is optional and defaults to DRAFT server-side. */
export interface ItemCreateRequest {
  name: string
  description?: string | null
  status?: ItemStatus
}

/** Mirrors `ItemUpdateRequest`; a full replacement, so `status` is required. */
export interface ItemUpdateRequest {
  name: string
  description?: string | null
  status: ItemStatus
}

/** Mirrors `PageResponse<T>`. */
export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

/** A single field violation inside a validation `ProblemDetail`. */
export interface FieldViolation {
  field: string
  message: string
}

/** Mirrors the RFC 7807 body produced by `GlobalExceptionHandler`. */
export interface ProblemDetail {
  type?: string
  title?: string
  status?: number
  detail?: string
  instance?: string
  errors?: FieldViolation[]
}
