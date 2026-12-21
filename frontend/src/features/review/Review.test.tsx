import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { beforeEach, describe, expect, it } from 'vitest'
import { renderPage } from '@/test/render'
import { server } from '@/test/server'
import type { AnswerRequest, ReviewDeck, SessionCard } from './api'
import { ReviewPage } from './ReviewPage'
import { SessionPage } from './SessionPage'
import { parseSettings, sessionPath, STATUSES, type SessionSettings } from './settings'

const deck: ReviewDeck = {
  domainSlug: 'bahasa-indonesia',
  domainName: 'Bahasa Indonesia',
  deckId: 'm1-core',
  deckTitle: 'First sentences',
  started: true,
  counts: { unseen: 12, notKnown: 3, hard: 0, known: 1, mastered: 2 },
}
const notStarted: ReviewDeck = {
  ...deck,
  deckId: 'm2-introductions',
  deckTitle: 'Introductions',
  started: false,
  counts: { unseen: 4, notKnown: 0, hard: 0, known: 0, mastered: 0 },
}

const card: SessionCard = {
  cardId: '00000000-0000-0000-0000-000000000001',
  direction: 'FORWARD',
  prompt: 'Saya',
  answer: 'Je',
  note: null,
  status: 'KNOWN',
  domainName: deck.domainName,
  deckTitle: deck.deckTitle,
}

let answers: AnswerRequest[]
let draws: URLSearchParams[]

beforeEach(() => {
  answers = []
  draws = []
  server.use(
    http.get('*/api/review/decks', () => HttpResponse.json([deck, notStarted])),
    http.get('*/api/review/session', ({ request }) => {
      draws.push(new URL(request.url).searchParams)
      return HttpResponse.json([card])
    }),
    http.post('*/api/review/answers', async ({ request }) => {
      answers.push((await request.json()) as AnswerRequest)
      return new HttpResponse(null, { status: 204 })
    }),
  )
})

describe('Review settings', () => {
  it('shows how each deck stands, and those not started apart', async () => {
    renderPage(<ReviewPage />)

    expect(await screen.findByRole('group', { name: 'Decks' })).toHaveTextContent(
      '12 new, 3 not known, 1 known, 2 mastered',
    )
    expect(screen.getByRole('group', { name: 'Decks not started yet' })).toHaveTextContent('Introductions')
    expect(screen.getByRole('button', { name: 'Choose a deck' })).toBeDisabled()
  })

  it('links to the cards of each deck, and opens with the deck of the address chosen', async () => {
    renderPage(<ReviewPage />, { path: '/review', url: '/review?deck=bahasa-indonesia/m1-core' })

    expect(await screen.findByRole('checkbox', { name: 'First sentences' })).toBeChecked()
    expect(screen.getByRole('checkbox', { name: 'Introductions' })).not.toBeChecked()
    expect(screen.getByRole('link', { name: 'Cards of Introductions' })).toHaveAttribute(
      'href',
      '/domains/bahasa-indonesia/decks/m2-introductions',
    )
  })

  it('tells how many cards the session will have', async () => {
    const user = userEvent.setup()
    renderPage(<ReviewPage />)

    await user.click(await screen.findByRole('checkbox', { name: 'First sentences' }))
    expect(screen.getByRole('button', { name: 'Review 10 cards' })).toBeEnabled()

    await user.click(screen.getByRole('radio', { name: 'All' }))
    expect(screen.getByRole('button', { name: 'Review 16 cards' })).toBeEnabled()

    await user.click(screen.getByRole('checkbox', { name: 'New' }))
    await user.click(screen.getByRole('checkbox', { name: 'Introductions' }))
    expect(screen.getByRole('button', { name: 'Review 4 cards' })).toBeEnabled()

    await user.click(screen.getByRole('checkbox', { name: 'Not known' }))
    await user.click(screen.getByRole('checkbox', { name: 'Known' }))
    expect(screen.getByRole('button', { name: 'No such card in these decks' })).toBeDisabled()
  })

  it('keeps all the settings in the address of the session', () => {
    const settings: SessionSettings = {
      decks: ['bahasa-indonesia/m1-core', 'java/jvm'],
      statuses: ['NOT_KNOWN', 'HARD'],
      direction: 'BOTH',
      count: 20,
    }

    const url = new URL(sessionPath(settings), 'http://localhost')
    expect(url.pathname).toBe('/review/session')
    expect(parseSettings(url.searchParams)).toEqual(settings)
  })
})

describe('Review session', () => {
  function openSession() {
    renderPage(<SessionPage />, {
      path: '/review/session',
      url: sessionPath({
        decks: ['bahasa-indonesia/m1-core'],
        statuses: [...STATUSES],
        direction: 'FORWARD',
        count: 5,
      }),
    })
    return userEvent.setup()
  }

  async function answerCard(user: ReturnType<typeof userEvent.setup>, answer: string) {
    await user.click(await screen.findByRole('button', { name: 'Show answer' }))
    await user.click(screen.getByRole('button', { name: answer }))
  }

  it('asks the server for the chosen cards and records each answer', async () => {
    const user = openSession()

    await answerCard(user, 'Hard')

    await waitFor(() => expect(answers).toHaveLength(1))
    expect(answers[0]).toMatchObject({ cardId: card.cardId, direction: 'FORWARD', answer: 'HARD' })
    expect(draws[0].getAll('deck')).toEqual(['bahasa-indonesia/m1-core'])
    expect(draws[0].get('count')).toBe('5')
    // The card comes back, hidden again.
    expect(screen.getByRole('button', { name: 'Show answer' })).toBeInTheDocument()
  })

  it('answers with the keyboard', async () => {
    const user = openSession()
    await screen.findByRole('button', { name: 'Show answer' })

    await user.keyboard(' 1')

    await waitFor(() => expect(answers).toHaveLength(1))
    expect(answers[0].answer).toBe('NOT_KNOWN')
  })

  it('ends with the cards that gave trouble, and goes over them again', async () => {
    const user = openSession()
    await answerCard(user, 'Not known')
    await answerCard(user, 'Knew it')
    await answerCard(user, 'Knew it')

    expect(await screen.findByRole('heading', { name: 'Session over' })).toBeInTheDocument()
    expect(screen.getByRole('listitem')).toHaveTextContent('Saya')

    await user.click(screen.getByRole('button', { name: 'Go over this card again' }))
    expect(screen.getByRole('button', { name: 'Show answer' })).toBeInTheDocument()
    expect(draws).toHaveLength(1)
  })

  it('draws new cards for another session', async () => {
    const user = openSession()
    await answerCard(user, 'Mastered')
    expect(await screen.findByText('No card gave you trouble.')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Draw new cards' }))

    expect(await screen.findByRole('button', { name: 'Show answer' })).toBeInTheDocument()
    expect(draws).toHaveLength(2)
  })

  it('can be finished at any time', async () => {
    const user = openSession()

    await user.click(await screen.findByRole('button', { name: 'Finish' }))

    expect(screen.getByRole('heading', { name: 'Session over' })).toBeInTheDocument()
  })

  it('says when an answer could not be saved', async () => {
    server.use(http.post('*/api/review/answers', () => HttpResponse.json({ detail: 'Nope.' }, { status: 500 })))
    const user = openSession()

    await answerCard(user, 'Hard')

    expect(await screen.findByRole('alert')).toHaveTextContent('could not be saved')
  })
})
