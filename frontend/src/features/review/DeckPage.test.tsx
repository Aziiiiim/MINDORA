import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { beforeEach, describe, expect, it } from 'vitest'
import { renderPage } from '@/test/render'
import { server } from '@/test/server'
import type { Deck, DeckCard } from './api'
import { DeckPage } from './DeckPage'

let cards: DeckCard[]

function setStatus(cardId: unknown, status: DeckCard['status']) {
  cards = cards.map((card) => (card.cardId === cardId ? { ...card, status } : card))
  return new HttpResponse(null, { status: 204 })
}

beforeEach(() => {
  cards = [
    { cardId: 'c1', front: 'saya', back: 'je', note: 'Neutral.', status: 'KNOWN' },
    { cardId: 'c2', front: 'kamu', back: 'tu', note: null, status: 'MASTERED' },
    { cardId: 'c3', front: 'kita', back: 'nous', note: null, status: 'NEW' },
  ]
  server.use(
    http.get('*/api/review/decks/bahasa-indonesia/m1-core', () =>
      HttpResponse.json({ domainName: 'Bahasa Indonesia', deckTitle: 'First sentences', cards } satisfies Deck),
    ),
    http.put('*/api/review/cards/:cardId/mastered', ({ params }) => setStatus(params.cardId, 'MASTERED')),
    http.delete('*/api/review/cards/:cardId/mastered', ({ params }) => setStatus(params.cardId, 'KNOWN')),
  )
})

function openDeck(deckId = 'm1-core') {
  renderPage(<DeckPage />, {
    path: '/domains/:slug/decks/:deckId',
    url: `/domains/bahasa-indonesia/decks/${deckId}`,
  })
  return userEvent.setup()
}

describe('DeckPage', () => {
  it('lists the cards with their status and links to review', async () => {
    openDeck()

    const items = within(await screen.findByRole('list', { name: 'Cards' })).getAllByRole('listitem')
    expect(items).toHaveLength(3)
    expect(items[0]).toHaveTextContent('sayajeNeutral.Known')
    expect(screen.getByRole('link', { name: 'Review this deck' })).toHaveAttribute(
      'href',
      '/review?deck=bahasa-indonesia%2Fm1-core',
    )
  })

  it('brings a mastered card back among the known ones', async () => {
    const user = openDeck()
    await user.click(await screen.findByRole('radio', { name: 'Mastered 1' }))
    expect(screen.getAllByRole('button')).toHaveLength(1)

    await user.click(screen.getByRole('button', { name: 'Bring back kamu' }))

    // No mastered card is left, so every card shows again.
    expect(await screen.findByRole('button', { name: 'Set aside kamu' })).toBeInTheDocument()
    expect(screen.getByRole('radio', { name: 'Known 2' })).toBeInTheDocument()
    expect(screen.getByRole('radio', { name: 'All 3' })).toBeChecked()
  })

  it('sets a card aside', async () => {
    const user = openDeck()

    await user.click(await screen.findByRole('button', { name: 'Set aside kita' }))

    expect(await screen.findByRole('button', { name: 'Bring back kita' })).toBeInTheDocument()
  })

  it('says when the change could not be saved', async () => {
    server.use(http.put('*/api/review/cards/:cardId/mastered', () => new HttpResponse(null, { status: 500 })))
    const user = openDeck()

    await user.click(await screen.findByRole('button', { name: 'Set aside kita' }))

    expect(await screen.findByRole('alert')).toBeInTheDocument()
  })

  it('says when the deck does not exist', async () => {
    server.use(http.get('*/api/review/decks/*', () => HttpResponse.json({ detail: 'No deck.' }, { status: 404 })))
    openDeck('nope')

    expect(await screen.findByText(/This deck doesn’t exist/)).toBeInTheDocument()
  })
})
