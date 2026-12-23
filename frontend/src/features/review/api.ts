import { useQuery } from '@tanstack/react-query'
import { api, unwrap } from '@/api/client'
import type { components } from '@/api/schema'

export type ReviewDeck = components['schemas']['ReviewDeckResponse']
export type ReviewCard = components['schemas']['ReviewCardResponse']

/** Every deck with all its cards: the review page and the deck pages share it. */
export function useReviewDecks() {
  return useQuery({
    queryKey: ['review', 'decks'],
    queryFn: () => unwrap(api.GET('/api/review/decks')),
  })
}

/** How a deck is named in the page's address: `<domain slug>/<deck id>`. */
export const deckKey = (deck: Pick<ReviewDeck, 'domainSlug' | 'deckId'>) => `${deck.domainSlug}/${deck.deckId}`
