import createClient from 'openapi-fetch'
import type { paths } from './schema'

/**
 * Typed HTTP client generated from the backend's OpenAPI specification (`npm run generate:api`).
 * Requests are same-origin: Vite proxies `/api` in development, Spring Boot serves the app in production.
 */
export const api = createClient<paths>({
  baseUrl: globalThis.location?.origin,
  // Resolve `fetch` at call time rather than at creation, so that test interceptors are honoured.
  fetch: (request) => globalThis.fetch(request),
})

/** An error response from the API, carrying the RFC 9457 problem detail message when there is one. */
export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

type ProblemDetail = { title?: string; detail?: string }

type FetchResult<T> = { data?: T; error?: unknown; response: Response }

/** Returns the response data, or throws an {@link ApiError} built from the problem detail. */
export async function unwrap<T>(request: Promise<FetchResult<T>>): Promise<T> {
  const { data, error, response } = await request
  if (!response.ok) {
    const problem = (error ?? {}) as ProblemDetail
    throw new ApiError(response.status, problem.detail ?? problem.title ?? `Request failed with status ${response.status}.`)
  }
  return data as T
}

/** A message for the user, whether the server answered with an error or could not be reached at all. */
export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    return error.message
  }
  return 'Mindora can’t reach the server. Check that the backend is running, then try again.'
}
