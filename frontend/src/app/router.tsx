import { createBrowserRouter, Link, type RouteObject } from 'react-router'
import { DomainPage } from '@/features/domains/DomainPage'
import { DomainsPage } from '@/features/domains/DomainsPage'
import { LessonPage } from '@/features/domains/LessonPage'
import { PlannedPage } from '@/features/placeholders/PlannedPage'
import { AppShell } from './AppShell'

export const routes: RouteObject[] = [
  {
    element: <AppShell />,
    children: [
      {
        index: true,
        element: (
          <PlannedPage
            title="Today"
            description="Your daily plan will live here: the cards due for review and the next step in each learning path."
          >
            <p>
              Start by{' '}
              <Link to="/domains" className="font-semibold text-primary underline underline-offset-4">
                adding the domains you study
              </Link>
              .
            </p>
          </PlannedPage>
        ),
      },
      {
        path: 'review',
        element: (
          <PlannedPage
            title="Review"
            description="Spaced-repetition sessions will live here, once flashcards are added in the MVP."
          />
        ),
      },
      { path: 'domains', element: <DomainsPage /> },
      { path: 'domains/:slug', element: <DomainPage /> },
      { path: 'domains/:slug/lessons/:lessonId', element: <LessonPage /> },
      {
        path: 'notes',
        element: (
          <PlannedPage title="Notes" description="Notes linked to your domains and lessons will live here." />
        ),
      },
      {
        path: 'progress',
        element: (
          <PlannedPage
            title="Progress"
            description="Your learning history and statistics will live here, built from every review and lesson."
          />
        ),
      },
      {
        path: '*',
        element: (
          <PlannedPage title="Page not found" description="This address doesn’t match any page in Mindora.">
            <Link to="/" className="font-semibold text-primary underline underline-offset-4">
              Go to Today
            </Link>
          </PlannedPage>
        ),
      },
    ],
  },
]

export const router = createBrowserRouter(routes)
