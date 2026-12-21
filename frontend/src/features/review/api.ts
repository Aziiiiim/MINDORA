import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, unwrap } from '@/api/client'
import type { components } from '@/api/schema'
import { todayKey } from '@/features/today/api'
import type { SessionSettings } from './settings'

export type ReviewDeck = components['schemas']['ReviewDeckResponse']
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
