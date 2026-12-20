import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { beforeEach, describe, expect, it } from 'vitest'
import { renderPage } from '@/test/render'
import { server } from '@/test/server'
import type { PracticeAnswer, PracticeCard, PracticeDeck } from './api'
import { PracticeDecksPage } from './PracticeDecksPage'
import { PracticePage } from './PracticePage'

const deck: PracticeDeck = {
  domainSlug: 'bahasa-indonesia',
  domainName: 'Bahasa Indonesia',
  deckId: 'm1-core',
  deckTitle: 'First sentences',
  cardCount: 2,
}

const cards: PracticeCard[] = [
  { cardId: '00000000-0000-0000-0000-000000000001', direction: 'FORWARD', prompt: 'Saya', answer: 'Je', note: null },
  { cardId: '00000000-0000-0000-0000-000000000002', direction: 'FORWARD', prompt: 'Kamu', answer: 'Tu', note: null },
]

let answers: PracticeAnswer[]

function openDeck() {
  renderPage(<PracticePage />, {
    path: '/review/practice/:slug/:deckId',
    url: '/review/practice/bahasa-indonesia/m1-core',
  })
}

async function answerShownCard(user: ReturnType<typeof userEvent.setup>, rating: string) {
  await user.click(await screen.findByRole('button', { name: 'Show answer' }))
  await user.click(screen.getByRole('button', { name: rating }))
}

describe('Practice', () => {
  beforeEach(() => {
    answers = []
    server.use(
      http.get('*/api/practice/decks', () => HttpResponse.json([deck])),
      http.get('*/api/practice/decks/bahasa-indonesia/m1-core/cards', () => HttpResponse.json(cards)),
      http.post('*/api/practice/answers', async ({ request }) => {
        answers.push((await request.json()) as PracticeAnswer)
        return new HttpResponse(null, { status: 204 })
      }),
    )
  })

  it('lists the decks that can be practised', async () => {
    renderPage(<PracticeDecksPage />)

    expect(await screen.findByRole('link', { name: /First sentences/ })).toHaveAttribute(
      'href',
      '/review/practice/bahasa-indonesia/m1-core',
    )
    expect(screen.getByText(/never changes when cards are due/)).toBeInTheDocument()
  })

  it('goes round the deck again and again', async () => {
    const user = userEvent.setup()
    openDeck()

    for (let i = 0; i < 5; i++) {
      await answerShownCard(user, 'Good')
    }

    expect(await screen.findByText('Round 3')).toBeInTheDocument()
    expect(screen.getByText(/5 answered/)).toBeInTheDocument()
    await expect.poll(() => answers.length).toBe(5)
    expect(new Set(answers.map((answer) => answer.cardId)).size).toBe(2)
    expect(answers.every((answer) => answer.rating === 'GOOD' && answer.durationMs! >= 0)).toBe(true)
  })

  it('brings a forgotten card back in the same round', async () => {
    const user = userEvent.setup()
    openDeck()

    const first = (await screen.findByRole('region', { name: 'Card' })).textContent
    await answerShownCard(user, 'Again')
    await answerShownCard(user, 'Good')

    expect(screen.getByText('Round 1')).toBeInTheDocument()
    expect((await screen.findByRole('region', { name: 'Card' })).textContent).toBe(first)
  })

  it('says when no card of the deck has been met yet', async () => {
    server.use(http.get('*/api/practice/decks/bahasa-indonesia/m1-core/cards', () => HttpResponse.json([])))

    openDeck()

    expect(await screen.findByText(/nothing to practise/)).toBeInTheDocument()
  })
})
