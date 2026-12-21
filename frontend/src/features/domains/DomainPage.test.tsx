import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { beforeEach, describe, expect, it } from 'vitest'
import { server } from '@/test/server'
import { renderPage } from '@/test/render'
import type { LearningDomainDetail } from './api'
import { DomainPage } from './DomainPage'

const bahasa: LearningDomainDetail = {
  slug: 'bahasa-indonesia',
  name: 'Bahasa Indonesia',
  description: 'Spoken, everyday Indonesian',
  paths: [
    {
      id: 'spoken-indonesian',
      title: 'Spoken Indonesian',
      description: null,
      modules: [
        {
          id: 'm1-foundations',
          title: 'Your first real sentences',
          steps: [
            { type: 'LESSON', id: 'm1-pronouns', title: 'Je, tu, nous', cardCount: null },
            { type: 'DECK', id: 'm1-core', title: 'First sentences', cardCount: 38 },
          ],
        },
        {
          id: 'm2-questions',
          title: 'Saying no and asking questions',
          steps: [{ type: 'DECK', id: 'm2-core', title: 'Questions', cardCount: 1 }],
        },
      ],
    },
  ],
}

function withProgress(completedLessons: string[], completedDecks: string[] = []) {
  server.use(
    http.get('*/api/domains/:slug/progress', () => HttpResponse.json({ completedLessons, completedDecks })),
  )
}

function openDomainPage(slug: string) {
  renderPage(<DomainPage />, { path: '/domains/:slug', url: `/domains/${slug}` })
}

describe('DomainPage', () => {
  beforeEach(() => withProgress([]))

  it('shows the learning path, module by module, in order', async () => {
    server.use(http.get('*/api/domains/bahasa-indonesia', () => HttpResponse.json(bahasa)))

    openDomainPage('bahasa-indonesia')

    expect(await screen.findByRole('heading', { level: 1, name: 'Bahasa Indonesia' })).toBeInTheDocument()
    const path = screen.getByRole('region', { name: 'Spoken Indonesian' })
    const modules = within(path).getAllByRole('heading', { level: 3 })
    expect(modules.map((heading) => heading.textContent)).toEqual([
      'Module 1Your first real sentences',
      'Module 2Saying no and asking questions',
    ])
  })

  it('says what each step is: a lesson, or a deck and its number of cards', async () => {
    server.use(http.get('*/api/domains/bahasa-indonesia', () => HttpResponse.json(bahasa)))

    openDomainPage('bahasa-indonesia')

    const lesson = (await screen.findByText('Je, tu, nous')).closest('li')!
    expect(lesson).toHaveTextContent('Lesson')
    expect(screen.getByText('First sentences').closest('li')).toHaveTextContent('38 cards')
    expect(screen.getByText('Questions').closest('li')).toHaveTextContent('1 card')
  })

  it('links each lesson to its reader and each deck to its cards, and marks the lessons that are done', async () => {
    server.use(http.get('*/api/domains/bahasa-indonesia', () => HttpResponse.json(bahasa)))
    withProgress(['m1-pronouns'])

    openDomainPage('bahasa-indonesia')

    const lesson = await screen.findByRole('link', { name: /Je, tu, nous/ })
    expect(lesson).toHaveAttribute('href', '/domains/bahasa-indonesia/lessons/m1-pronouns')
    expect(await within(lesson).findByText('Done')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /First sentences/ })).toHaveAttribute(
      'href',
      '/domains/bahasa-indonesia/decks/m1-core',
    )
  })

  it('lets the learner mark a deck as done, and undo it', async () => {
    let completedDecks: string[] = []
    server.use(
      http.get('*/api/domains/bahasa-indonesia', () => HttpResponse.json(bahasa)),
      http.get('*/api/domains/bahasa-indonesia/progress', () =>
        HttpResponse.json({ completedLessons: [], completedDecks }),
      ),
      http.put('*/api/domains/bahasa-indonesia/decks/:deckId/completion', ({ params }) => {
        completedDecks = [String(params.deckId)]
        return new HttpResponse(null, { status: 204 })
      }),
      http.delete('*/api/domains/bahasa-indonesia/decks/:deckId/completion', () => {
        completedDecks = []
        return new HttpResponse(null, { status: 204 })
      }),
    )
    const user = userEvent.setup()

    openDomainPage('bahasa-indonesia')

    await user.click(await screen.findByRole('button', { name: 'Mark First sentences as done' }))
    expect(completedDecks).toEqual(['m1-core'])
    await user.click(await screen.findByRole('button', { name: 'Mark First sentences as not done' }))
    expect(completedDecks).toEqual([])
    expect(await screen.findByRole('button', { name: 'Mark First sentences as done' })).toBeInTheDocument()
  })

  it('shows the decks that are done', async () => {
    server.use(http.get('*/api/domains/bahasa-indonesia', () => HttpResponse.json(bahasa)))
    withProgress([], ['m1-core'])

    openDomainPage('bahasa-indonesia')

    expect(await screen.findByRole('button', { name: 'Mark First sentences as not done' })).toHaveTextContent('Done')
    expect(screen.getByRole('button', { name: 'Mark Questions as done' })).toBeInTheDocument()
  })

  it('still shows the path when progress cannot be loaded', async () => {
    server.use(
      http.get('*/api/domains/bahasa-indonesia', () => HttpResponse.json(bahasa)),
      http.get('*/api/domains/bahasa-indonesia/progress', () => HttpResponse.error()),
    )

    openDomainPage('bahasa-indonesia')

    expect(await screen.findByRole('link', { name: /Je, tu, nous/ })).toHaveTextContent('Lesson')
  })

  it('explains that a domain has no path yet', async () => {
    server.use(http.get('*/api/domains/bahasa-indonesia', () => HttpResponse.json({ ...bahasa, paths: [] })))

    openDomainPage('bahasa-indonesia')

    expect(await screen.findByText(/no learning path yet/)).toBeInTheDocument()
  })

  it('says when the domain does not exist', async () => {
    server.use(
      http.get('*/api/domains/unknown', () =>
        HttpResponse.json({ status: 404, detail: "No learning domain with slug 'unknown'." }, { status: 404 }),
      ),
    )

    openDomainPage('unknown')

    expect(await screen.findByText(/This domain doesn’t exist/)).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'All domains' })).toHaveAttribute('href', '/domains')
  })
})
