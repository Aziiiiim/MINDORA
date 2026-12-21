import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, unwrap } from '@/api/client'
import type { components } from '@/api/schema'
import { todayKey } from '@/features/today/api'
import type { SessionSettings } from './settings'

export type ReviewDeck = components['schemas']['ReviewDeckResponse']
export type Deck = components['schemas']['DeckCardsResponse']
export type DeckCard = components['schemas']['DeckCardResponse']
export type SessionCard = components['schemas']['SessionCardResponse']
export type AnswerRequest = components['schemas']['AnswerRequest']
export type Answer = AnswerRequest['answer']
export type CardStatus = SessionCard['status']

const decksKey = ['review', 'decks']

export function useReviewDecks() {
  return useQuery({
    queryKey: decksKey,
    queryFn: () => unwrap(api.GET('/api/review/decks')),
  })
}

/** A deck's cards, in deck order, with their status. */
export function useDeck(slug: string, deckId: string) {
  return useQuery({
    queryKey: [...decksKey, slug, deckId],
    queryFn: () => unwrap(api.GET('/api/review/decks/{slug}/{deckId}', { params: { path: { slug, deckId } } })),
  })
}

/** Sets a card aside, or brings it back among the known ones. */
export function useSetMastered(slug: string, deckId: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ cardId, mastered }: { cardId: string; mastered: boolean }) => {
      const params = { params: { path: { cardId } } }
      return unwrap(
        mastered
          ? api.PUT('/api/review/cards/{cardId}/mastered', params)
          : api.DELETE('/api/review/cards/{cardId}/mastered', params),
      )
    },
    onSuccess: async () => {
      void queryClient.invalidateQueries({ queryKey: todayKey })
      // Every deck list counts mastered cards. Waits for this deck, so the button changes with the card.
      void queryClient.invalidateQueries({ queryKey: decksKey, exact: true })
      await queryClient.invalidateQueries({ queryKey: [...decksKey, slug, deckId] })
    },
  })
}

/** Draws the cards of a session. Refetching draws others. */
export function useSessionCards({ decks, statuses, direction, count }: SessionSettings) {
  return useQuery({
    queryKey: ['review-session', decks, statuses, direction, count],
    queryFn: () =>
      unwrap(
        api.GET('/api/review/session', {
          params: { query: { deck: decks, status: statuses, direction, count: count ?? undefined } },
        }),
      ),
    // The session runs on the cards drawn at the start: only the learner asks for new ones.
    staleTime: Infinity,
    refetchOnWindowFocus: false,
    gcTime: 0,
  })
}

/** Records an answer. The session goes on without waiting for the server. */
export function useAnswer() {
  const queryClient = useQueryClient()
  return useMutation({
    // One at a time: the last answer to a card decides its status, so they must arrive in order.
    scope: { id: 'review-answers' },
    mutationFn: (answer: AnswerRequest) => unwrap(api.POST('/api/review/answers', { body: answer })),
    onSettled: () => {
      void queryClient.invalidateQueries({ queryKey: decksKey })
      void queryClient.invalidateQueries({ queryKey: todayKey })
    },
  })
}
