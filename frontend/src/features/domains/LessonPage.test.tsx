import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { beforeEach, describe, expect, it } from 'vitest'
import { fakeNotesApi } from '@/test/notesApi'
import { server } from '@/test/server'
import { renderPage } from '@/test/render'
import type { LearningDomainDetail, Lesson } from './api'
import { LessonPage } from './LessonPage'

const pronouns: Lesson = {
  id: 'm1-pronouns',
  title: 'Je, tu, nous',
  domainSlug: 'bahasa-indonesia',
  domainName: 'Bahasa Indonesia',
  body: [
    'Les pronoms ne changent **jamais** de forme.',
    '',
    '| Indonésien | Français |',
    '|---|---|',
    '| `aku` | je |',
    '',
    '<script>alert("no")</script><b>raw</b>',
  ].join('\n'),
}

const bahasa: LearningDomainDetail = {
  slug: 'bahasa-indonesia',
  name: 'Bahasa Indonesia',
  description: null,
  paths: [
    {
      id: 'spoken',
      title: 'Spoken',
      description: null,
      modules: [
        {
          id: 'm1',
          title: 'First sentences',
          steps: [
            { type: 'LESSON', id: 'm1-pronouns', title: 'Je, tu, nous', cardCount: null },
            { type: 'LESSON', id: 'm1-sentence-order', title: 'L’ordre des mots', cardCount: null },
          ],
        },
      ],
    },
  ],
}

function openLesson(lessonId = 'm1-pronouns') {
  return renderPage(<LessonPage />, {
    path: '/domains/:slug/lessons/:lessonId',
    url: `/domains/bahasa-indonesia/lessons/${lessonId}`,
  })
}

describe('LessonPage', () => {
  let completed: string[]
  let notesApi: ReturnType<typeof fakeNotesApi>

  beforeEach(() => {
    completed = []
    server.use(
      http.get('*/api/domains/bahasa-indonesia/lessons/m1-pronouns', () => HttpResponse.json(pronouns)),
      http.get('*/api/domains/bahasa-indonesia', () => HttpResponse.json(bahasa)),
      http.get('*/api/domains/bahasa-indonesia/progress', () =>
        HttpResponse.json({ completedLessons: completed, completedDecks: [] }),
      ),
      http.put('*/api/domains/bahasa-indonesia/lessons/:lessonId/completion', ({ params }) => {
        completed = [...completed, String(params.lessonId)]
        return new HttpResponse(null, { status: 204 })
      }),
      http.delete('*/api/domains/bahasa-indonesia/lessons/:lessonId/completion', ({ params }) => {
        completed = completed.filter((id) => id !== params.lessonId)
        return new HttpResponse(null, { status: 204 })
      }),
    )
    notesApi = fakeNotesApi()
  })

  it('renders the lesson Markdown, tables included', async () => {
    openLesson()

    expect(await screen.findByRole('heading', { level: 1, name: 'Je, tu, nous' })).toBeInTheDocument()
    expect(screen.getByText('jamais').tagName).toBe('STRONG')
    expect(screen.getByRole('table')).toHaveTextContent('aku')
    expect(screen.getByRole('link', { name: 'Bahasa Indonesia' })).toHaveAttribute(
      'href',
      '/domains/bahasa-indonesia',
    )
  })

  it('does not render raw HTML from the lesson', async () => {
    const { container } = openLesson()

    await screen.findByRole('table')
    expect(container.querySelector('script')).toBeNull()
    expect(container.querySelector('b')).toBeNull()
  })

  it('lets Arabic text read right to left and gives it room', async () => {
    server.use(
      http.get('*/api/domains/bahasa-indonesia/lessons/m1-pronouns', () =>
        HttpResponse.json({
          ...pronouns,
          body: [
            'ࡴ۬لْحَمْدُ لِلهِ رَبِّ ࡴ۬لْعَٰلَمِينَ',
            '',
            '> مَلِكِ يَوْمِ ࡴ۬لدِّينِ',
            '',
            'Le mot رَبِّ veut dire Seigneur.',
            '',
            'Sans arabe.',
            '',
            '- ࡲٜهْدِنَا ࡰ۬لصِّرَٰطَ',
            '- Guide-nous.',
          ].join('\n'),
        }),
      ),
    )
    openLesson()

    const verse = await screen.findByText(/لِلهِ/)
    expect(verse).toHaveAttribute('dir', 'rtl')
    expect(verse).toHaveAttribute('data-arabic')
    // The quote itself turns, so that its mark moves to the right.
    expect(screen.getByText(/يَوْمِ/).closest('blockquote')).toHaveAttribute('dir', 'rtl')
    const quoting = screen.getByText(/veut dire Seigneur/)
    expect(quoting).not.toHaveAttribute('dir')
    expect(quoting).toHaveAttribute('data-arabic')
    const french = screen.getByText('Sans arabe.')
    expect(french).not.toHaveAttribute('dir')
    expect(french).not.toHaveAttribute('data-arabic')
    // In a list that starts in Arabic, a French item turns back to left to right.
    expect(screen.getByRole('list')).toHaveAttribute('dir', 'rtl')
    expect(screen.getByText('Guide-nous.')).toHaveAttribute('dir', 'ltr')
  })

  it('marks the lesson as done, then as not done', async () => {
    const user = userEvent.setup()
    openLesson()

    await user.click(await screen.findByRole('button', { name: 'Mark as done' }))

    expect(await screen.findByText('Lesson done')).toBeInTheDocument()
    expect(completed).toEqual(['m1-pronouns'])

    await user.click(screen.getByRole('button', { name: 'Mark as not done' }))

    expect(await screen.findByRole('button', { name: 'Mark as done' })).toBeInTheDocument()
    expect(completed).toEqual([])
  })

  it('rolls back and explains when the server refuses the change', async () => {
    server.use(
      http.put('*/api/domains/bahasa-indonesia/lessons/:lessonId/completion', () =>
        HttpResponse.json({ status: 500, detail: 'Database unavailable.' }, { status: 500 }),
      ),
    )
    const user = userEvent.setup()
    openLesson()

    await user.click(await screen.findByRole('button', { name: 'Mark as done' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Database unavailable.')
    expect(screen.getByRole('button', { name: 'Mark as done' })).toBeInTheDocument()
  })

  it('links to the next lesson of the path', async () => {
    openLesson()

    const next = await screen.findByRole('link', { name: /Next lesson/ })
    expect(next).toHaveTextContent('L’ordre des mots')
    expect(next).toHaveAttribute('href', '/domains/bahasa-indonesia/lessons/m1-sentence-order')
  })

  it('says when the lesson does not exist', async () => {
    server.use(
      http.get('*/api/domains/bahasa-indonesia/lessons/unknown', () =>
        HttpResponse.json({ status: 404, detail: 'No lesson.' }, { status: 404 }),
      ),
    )

    openLesson('unknown')

    expect(await screen.findByText(/This lesson doesn’t exist/)).toBeInTheDocument()
  })

  it('keeps notes on the lesson', async () => {
    const user = userEvent.setup()
    openLesson()

    await user.type(await screen.findByLabelText('A note on this lesson'), 'Dia is he and she.')
    await user.click(screen.getByRole('button', { name: 'Add note' }))

    expect(await screen.findByText('Dia is he and she.')).toBeInTheDocument()
    expect(notesApi.notes()[0]).toMatchObject({ domainSlug: 'bahasa-indonesia', lessonId: 'm1-pronouns' })
  })
})
