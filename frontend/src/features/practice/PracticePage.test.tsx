import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { beforeEach, describe, expect, it } from 'vitest'
import { renderPage } from '@/test/render'
import { server } from '@/test/server'
import { practicePath, type PracticeAnswer, type PracticeCard, type PracticeDeck } from './api'
import { PracticeDecksPage } from './PracticeDecksPage'
import { PracticePage } from './PracticePage'

const deck: PracticeDeck = {
  domainSlug: 'bahasa-indonesia',
  domainName: 'Bahasa Indonesia',
  deckId: 'm1-core',
  deckTitle: 'First sentences',
  cardCount: 2,
}
const secondDeck: PracticeDeck = { ...deck, deckId: 'm2-introductions', deckTitle: 'Introductions' }
const origin = { domainName: deck.domainName, deckTitle: deck.deckTitle }

const cards: PracticeCard[] = [
  { cardId: '00000000-0000-0000-0000-000000000001', direction: 'FORWARD', prompt: 'Saya', answer: 'Je', note: null, ...origin },
  { cardId: '00000000-0000-0000-0000-000000000002', direction: 'FORWARD', prompt: 'Kamu', answer: 'Tu', note: null, ...origin },
]

let answers: PracticeAnswer[]
let requestedDecks: string[]

function openDecks(...keys: string[]) {
  renderPage(<PracticePage />, {
    path: '/review/practice/session',
    url: practicePath(keys),
  })
}

async function answerShownCard(user: ReturnType<typeof userEvent.setup>, rating: string) {
  await user.click(await screen.findByRole('button', { name: 'Show answer' }))
  await user.click(screen.getByRole('button', { name: rating }))
}

describe('Practice', () => {
  beforeEach(() => {
    answers = []
    requestedDecks = []
    server.use(
      http.get('*/api/practice/decks', () => HttpResponse.json([deck])),
      http.get('*/api/practice/cards', ({ request }) => {
        requestedDecks = new URL(request.url).searchParams.getAll('deck')
        return HttpResponse.json(cards)
      }),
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
      practicePath(['bahasa-indonesia/m1-core']),
    )
    expect(screen.getByText(/never changes when cards are due/)).toBeInTheDocument()
    expect(screen.queryByRole('checkbox')).not.toBeInTheDocument()
  })

  it('practises all decks together, or only those ticked', async () => {
    server.use(http.get('*/api/practice/decks', () => HttpResponse.json([deck, secondDeck])))
    const user = userEvent.setup()
    renderPage(<PracticeDecksPage />)

    expect(await screen.findByRole('link', { name: 'Practise all decks together' })).toHaveAttribute(
      'href',
      practicePath(['bahasa-indonesia/m1-core', 'bahasa-indonesia/m2-introductions']),
    )

    await user.click(screen.getByRole('checkbox', { name: 'Combine Introductions' }))

    expect(screen.getByRole('link', { name: 'Practise 1 deck' })).toHaveAttribute(
      'href',
      practicePath(['bahasa-indonesia/m2-introductions']),
    )
  })

  it('loads several decks at once and says where each card comes from', async () => {
    openDecks('bahasa-indonesia/m1-core', 'bahasa-indonesia/m2-introductions')

    expect(await screen.findByText('Bahasa Indonesia, First sentences')).toBeInTheDocument()
    expect(requestedDecks).toEqual(['bahasa-indonesia/m1-core', 'bahasa-indonesia/m2-introductions'])
  })

  it('goes round the deck again and again, without counting', async () => {
    const user = userEvent.setup()
    openDecks('bahasa-indonesia/m1-core')

    for (let i = 0; i < 5; i++) {
      await answerShownCard(user, 'Good')
    }

    expect(await screen.findByRole('button', { name: 'Show answer' })).toBeInTheDocument()
    expect(screen.queryByText(/round|answered|left/i)).not.toBeInTheDocument()
    await expect.poll(() => answers.length).toBe(5)
    expect(new Set(answers.map((answer) => answer.cardId)).size).toBe(2)
    expect(answers.every((answer) => answer.rating === 'GOOD' && answer.durationMs! >= 0)).toBe(true)
  })

  it('brings a forgotten card back', async () => {
    const user = userEvent.setup()
    openDecks('bahasa-indonesia/m1-core')

    const first = (await screen.findByRole('region', { name: 'Card' })).textContent
    await answerShownCard(user, 'Again')
    await answerShownCard(user, 'Good')

    expect((await screen.findByRole('region', { name: 'Card' })).textContent).toBe(first)
  })

  it('says when the deck is not open yet', async () => {
    server.use(http.get('*/api/practice/cards', () => HttpResponse.json([])))

    openDecks('bahasa-indonesia/m1-core')

    expect(await screen.findByText(/nothing to practise/)).toBeInTheDocument()
  })
})
