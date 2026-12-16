import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render } from '@testing-library/react'
import type { ReactElement } from 'react'
import { createMemoryRouter } from 'react-router'
import { RouterProvider } from 'react-router/dom'

type RenderPageOptions = {
  /** The route pattern the page is mounted on, e.g. `/domains/:slug`. */
  path?: string
  /** The URL to open, e.g. `/domains/bahasa-indonesia`. */
  url?: string
}

/**
 * Renders a page inside a router and a fresh query cache. Retries are disabled so that errors
 * surface immediately.
 */
export function renderPage(page: ReactElement, { path = '/', url = path }: RenderPageOptions = {}) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  const router = createMemoryRouter([{ path, element: page }], { initialEntries: [url] })
  return render(
    <QueryClientProvider client={queryClient}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  )
}
