import { screen, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { beforeEach, describe, expect, it } from 'vitest'
import { renderPage } from '@/test/render'
import { server } from '@/test/server'
import type { ReviewDeck } from './api'
import { DeckPage } from './DeckPage'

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
  ],
}

beforeEach(() => {
  server.use(http.get('*/api/review/decks', () => HttpResponse.json([deck])))
})

function openDeck(deckId = 'm1-core') {
  renderPage(<DeckPage />, {
    path: '/domains/:slug/decks/:deckId',
    url: `/domains/bahasa-indonesia/decks/${deckId}`,
  })
}

describe('DeckPage', () => {
  it('lists the cards in deck order and links to review', async () => {
    openDeck()

    const items = within(await screen.findByRole('list', { name: 'Cards' })).getAllByRole('listitem')
    expect(items).toHaveLength(2)
    expect(items[0]).toHaveTextContent('sayajeNeutral.')
    expect(screen.getByRole('heading', { name: 'First sentences' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Review this deck' })).toHaveAttribute(
      'href',
      '/review?deck=bahasa-indonesia%2Fm1-core',
    )
  })

  it('lets Arabic cards read right to left', async () => {
    const verses: ReviewDeck = {
      ...deck,
      cards: [{ cardId: 'v1', front: 'ࡰ۬لرَّحْمَٰنِ ࡴ۬لرَّحِيمِ', back: 'le Tout Miséricordieux', note: null }],
    }
    server.use(http.get('*/api/review/decks', () => HttpResponse.json([verses])))
    openDeck()

    const front = await screen.findByText('ࡰ۬لرَّحْمَٰنِ ࡴ۬لرَّحِيمِ')
    expect(front).toHaveAttribute('dir', 'rtl')
    expect(front).toHaveAttribute('data-arabic')
    expect(screen.getByText('le Tout Miséricordieux')).not.toHaveAttribute('data-arabic')
  })

  it('says when the deck does not exist', async () => {
    openDeck('nope')

    expect(await screen.findByText(/This deck has no cards/)).toBeInTheDocument()
  })
})
