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

export function usePracticeCards(slug: string, deckId: string) {
  return useQuery({
    queryKey: ['practice', 'cards', slug, deckId],
    queryFn: () =>
      unwrap(api.GET('/api/practice/decks/{slug}/{deckId}/cards', { params: { path: { slug, deckId } } })),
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
