import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, unwrap } from '@/api/client'
import type { components } from '@/api/schema'
import { todayKey } from '@/features/today/api'

export type PracticeDeck = components['schemas']['PracticeDeckResponse']
export type PracticeCard = components['schemas']['PracticeCardResponse']
export type PracticeAnswer = components['schemas']['PracticeAnswerRequest']

export function usePracticeDecks() {
  return useQuery({
    queryKey: ['practice', 'decks'],
    queryFn: () => unwrap(api.GET('/api/practice/decks')),
  })
}

/** How a deck is named in the page's address and in the API: `<domain slug>/<deck id>`. */
export const deckKey = (deck: PracticeDeck) => `${deck.domainSlug}/${deck.deckId}`

/** The address that practises these decks together. */
export function practicePath(deckKeys: string[]) {
  return `/review/practice/session?${new URLSearchParams(deckKeys.map((key) => ['deck', key]))}`
}

export function usePracticeCards(deckKeys: string[]) {
  return useQuery({
    queryKey: ['practice', 'cards', deckKeys],
    queryFn: () => unwrap(api.GET('/api/practice/cards', { params: { query: { deck: deckKeys } } })),
    // The loop runs on the cards loaded at the start; reloading them would restart it.
    staleTime: Infinity,
    refetchOnWindowFocus: false,
    // Forgotten on leaving: a lesson done or a review since then may have opened more cards.
    gcTime: 0,
  })
}

/** Records a practice answer. It never changes when the card is due. */
export function usePractise() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (answer: PracticeAnswer) => unwrap(api.POST('/api/practice/answers', { body: answer })),
    onSettled: () => queryClient.invalidateQueries({ queryKey: todayKey }),
  })
}
