import { createBrowserRouter, Link, type RouteObject } from 'react-router'
import { CapturePage } from '@/features/capture/CapturePage'
import { DomainPage } from '@/features/domains/DomainPage'
import { DomainsPage } from '@/features/domains/DomainsPage'
import { LessonPage } from '@/features/domains/LessonPage'
import { NotesPage } from '@/features/notes/NotesPage'
import { PracticeDecksPage } from '@/features/practice/PracticeDecksPage'
import { PracticePage } from '@/features/practice/PracticePage'
import { PlannedPage } from '@/features/placeholders/PlannedPage'
import { ReviewPage } from '@/features/review/ReviewPage'
import { TodayPage } from '@/features/today/TodayPage'
import { AppShell } from './AppShell'

export const routes: RouteObject[] = [
  {
    element: <AppShell />,
    children: [
      { index: true, element: <TodayPage /> },
      { path: 'review', element: <ReviewPage /> },
      { path: 'review/practice', element: <PracticeDecksPage /> },
      { path: 'review/practice/:slug/:deckId', element: <PracticePage /> },
      { path: 'domains', element: <DomainsPage /> },
      { path: 'domains/:slug', element: <DomainPage /> },
      { path: 'domains/:slug/lessons/:lessonId', element: <LessonPage /> },
      { path: 'capture', element: <CapturePage /> },
      { path: 'notes', element: <NotesPage /> },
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
