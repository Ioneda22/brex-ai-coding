import type { ProblemDetail } from './types'

/** Base path for every API call. Vite proxies it to the backend in development. */
const API_BASE = '/api'

/**
 * A failed HTTP call. Carries the parsed `ProblemDetail` when the backend sent one,
 * so views can show `detail` and forms can map `errors` onto their fields.
 */
export class ApiError extends Error {
  readonly status: number
  readonly problem: ProblemDetail | null

  constructor(message: string, status: number, problem: ProblemDetail | null) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.problem = problem
  }

  /** Field name -> first message, for inline form errors. */
  fieldErrors(): Record<string, string> {
    const errors: Record<string, string> = {}
    for (const violation of this.problem?.errors ?? []) {
      errors[violation.field] ??= violation.message
    }
    return errors
  }
}

interface RequestOptions {
  method?: string
  body?: unknown
  query?: Record<string, string | number | boolean | undefined | null>
  signal?: AbortSignal
}

function buildUrl(path: string, query: RequestOptions['query']): string {
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(query ?? {})) {
    if (value !== undefined && value !== null && value !== '') {
      params.append(key, String(value))
    }
  }
  const search = params.toString()
  return `${API_BASE}${path}${search ? `?${search}` : ''}`
}

async function readProblem(response: Response): Promise<ProblemDetail | null> {
  try {
    return (await response.json()) as ProblemDetail
  } catch {
    return null
  }
}

/**
 * Single entry point for HTTP. Every call in `api/` goes through here, so error
 * handling, JSON encoding and query building live in one place.
 */
export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', body, query, signal } = options

  let response: Response
  try {
    response = await fetch(buildUrl(path, query), {
      method,
      signal,
      headers: body === undefined ? { Accept: 'application/json' } : {
        Accept: 'application/json',
        'Content-Type': 'application/json',
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch (cause) {
    if (cause instanceof DOMException && cause.name === 'AbortError') {
      throw cause
    }
    throw new ApiError('Could not reach the server. Is the backend running?', 0, null)
  }

  if (!response.ok) {
    const problem = await readProblem(response)
    const message = problem?.detail ?? problem?.title ?? `Request failed with status ${response.status}`
    throw new ApiError(message, response.status, problem)
  }

  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}
