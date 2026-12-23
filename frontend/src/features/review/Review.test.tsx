import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { beforeEach, describe, expect, it } from 'vitest'
import { renderPage } from '@/test/render'
import { server } from '@/test/server'
import type { ReviewDeck } from './api'
import { ReviewPage } from './ReviewPage'
import { buildSession } from './session'
import { SessionPage } from './SessionPage'

const deck: ReviewDeck = {
  domainSlug: 'bahasa-indonesia',
  domainName: 'Bahasa Indonesia',
  deckId: 'm1-core',
  deckTitle: 'First sentences',
  reversible: true,
  started: true,
  cards: [
    { cardId: 'c1', front: 'saya', back: 'je', note: 'Neutral.' },
    { cardId: 'c2', front: 'kamu', back: 'tu', note: null },
    { cardId: 'c3', front: 'kita', back: 'nous', note: null },
  ],
}
const notStarted: ReviewDeck = {
  ...deck,
  deckId: 'm2-introductions',
  deckTitle: 'Introductions',
  reversible: false,
  started: false,
  cards: [{ cardId: 'c4', front: 'nama', back: 'nom', note: null }],
}

beforeEach(() => {
  server.use(http.get('*/api/review/decks', () => HttpResponse.json([deck, notStarted])))
})

function openReview(url = '/review') {
  renderPage(<ReviewPage />, { path: '/review', url, routes: [{ path: '/review/session', element: <SessionPage /> }] })
  return userEvent.setup()
}

describe('Review page', () => {
  it('lists the decks, those not started apart, and links to their cards', async () => {
    openReview()

    expect(await screen.findByRole('group', { name: 'Decks' })).toHaveTextContent('First sentences')
    expect(screen.getByRole('group', { name: 'Decks' })).toHaveTextContent('3 cards')
    expect(screen.getByRole('group', { name: 'Decks not started yet' })).toHaveTextContent('Introductions')
    expect(screen.getByRole('link', { name: 'Cards of Introductions' })).toHaveAttribute(
      'href',
      '/domains/bahasa-indonesia/decks/m2-introductions',
    )
    expect(screen.getByRole('button', { name: 'Choose a deck' })).toBeDisabled()
  })

  it('picks every card of a chosen deck, and lets some be unticked', async () => {
    const user = openReview()

    await user.click(await screen.findByRole('checkbox', { name: 'First sentences' }))
    const cards = screen.getByRole('group', { name: 'Cards of First sentences' })
    expect(within(cards).getAllByRole('checkbox')).toHaveLength(3)
    expect(screen.getByRole('button', { name: 'Review 3 cards' })).toBeEnabled()

    await user.click(within(cards).getByRole('checkbox', { name: 'kamu' }))
    expect(screen.getByRole('button', { name: 'Review 2 cards' })).toBeEnabled()

    await user.click(within(cards).getByRole('button', { name: 'None' }))
    expect(screen.getByRole('button', { name: 'Choose a card' })).toBeDisabled()

    await user.click(within(cards).getByRole('button', { name: 'All' }))
    await user.click(screen.getByRole('checkbox', { name: 'Introductions' }))
    expect(screen.getByRole('button', { name: 'Review 4 cards' })).toBeEnabled()
  })

  it('opens with the deck of the address chosen', async () => {
    openReview('/review?deck=bahasa-indonesia/m1-core')

    expect(await screen.findByRole('checkbox', { name: 'First sentences' })).toBeChecked()
    expect(screen.getByRole('checkbox', { name: 'Introductions' })).not.toBeChecked()
  })

  it('offers the side shown only for decks reviewed both ways', async () => {
    const user = openReview()

    await user.click(await screen.findByRole('checkbox', { name: 'Introductions' }))
    expect(screen.queryByRole('group', { name: 'Side shown' })).not.toBeInTheDocument()

    await user.click(screen.getByRole('checkbox', { name: 'First sentences' }))
    expect(screen.getByRole('group', { name: 'Side shown' })).toBeInTheDocument()
  })
})

describe('Review session', () => {
  async function startSession(user: ReturnType<typeof userEvent.setup>) {
    await user.click(await screen.findByRole('checkbox', { name: 'First sentences' }))
    const cards = screen.getByRole('group', { name: 'Cards of First sentences' })
    await user.click(within(cards).getByRole('checkbox', { name: 'kamu' }))
    await user.click(within(cards).getByRole('checkbox', { name: 'kita' }))
    await user.click(screen.getByRole('button', { name: 'Review 1 card' }))
  }

  it('shows the answer when the card is touched, then goes on with Next', async () => {
    const user = openReview()
    await startSession(user)

    expect(screen.getByText('1 / 1')).toBeInTheDocument()
    expect(screen.queryByText('je')).not.toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Show the answer: saya' }))
    expect(screen.getByText('je')).toBeInTheDocument()
    expect(screen.getByText('Neutral.')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Next' }))
    expect(screen.getByRole('heading', { name: 'Session over' })).toBeInTheDocument()
    expect(screen.getByText('You went through 1 card.')).toBeInTheDocument()
  })

  it('works with the keyboard, and goes through the cards again', async () => {
    const user = openReview()
    await startSession(user)
    // Leaves the Review button, which had the focus.
    ;(document.activeElement as HTMLElement).blur()

    await user.keyboard(' ')
    expect(screen.getByText('je')).toBeInTheDocument()
    await user.keyboard(' ')
    expect(screen.getByRole('heading', { name: 'Session over' })).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Go through them again' }))
    expect(screen.getByRole('button', { name: 'Show the answer: saya' })).toBeInTheDocument()
  })

  it('sends back to the review page when opened without cards', async () => {
    renderPage(<SessionPage />, { path: '/review/session', routes: [{ path: '/review', element: <p>Review page</p> }] })

    expect(await screen.findByText('Review page')).toBeInTheDocument()
  })
})

describe('buildSession', () => {
  const picked = new Set(['c1', 'c2', 'c4'])

  it('keeps only the cards picked', () => {
    const cards = buildSession([deck, notStarted], picked, 'FORWARD')

    expect(cards.map((card) => card.prompt).sort()).toEqual(['kamu', 'nama', 'saya'])
    expect(cards.every((card) => !card.reversed)).toBe(true)
  })

  it('shows the back first the other way round, except for one-way decks', () => {
    const cards = buildSession([deck, notStarted], picked, 'REVERSE')

    expect(cards.find((card) => card.cardId === 'c1')).toMatchObject({ prompt: 'je', answer: 'saya', reversed: true })
    expect(cards.find((card) => card.cardId === 'c4')).toMatchObject({ prompt: 'nama', reversed: false })
  })

  it('picks a side for each card when both are asked', () => {
    const sides = [0.1, 0.9]
    let call = 0
    const cards = buildSession([deck], new Set(['c1', 'c2']), 'BOTH', () => sides[call++ % 2])

    expect(cards.map((card) => card.reversed).sort()).toEqual([false, true])
  })
})
