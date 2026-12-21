import { QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { RouterProvider } from 'react-router/dom'
import { createQueryClient } from './app/queryClient'
import { router } from './app/router'
import { SessionGate } from './features/session/SessionGate'
import { applyTheme, currentTheme } from './features/settings/theme'
import './index.css'

// index.html has already set the theme; this matches the browser's interface to it.
applyTheme(currentTheme())

const queryClient = createQueryClient()

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <SessionGate>
        <RouterProvider router={router} />
      </SessionGate>
    </QueryClientProvider>
  </StrictMode>,
)
