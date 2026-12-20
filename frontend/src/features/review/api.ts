import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, unwrap } from '@/api/client'
import type { components } from '@/api/schema'
import { todayKey } from '@/features/today/api'

export type ReviewSession = components['schemas']['ReviewSessionResponse']
export type ReviewCard = components['schemas']['ReviewCardResponse']
export type Answer = components['schemas']['AnswerRequest']
export type Rating = Answer['rating']

const sessionKey = ['review', 'session']

export function useReviewSession() {
  return useQuery({
    queryKey: sessionKey,
    queryFn: () => unwrap(api.GET('/api/review/session')),
    // A session follows the clock: refresh it when coming back to the app, not in the middle of a card.
    refetchOnWindowFocus: false,
  })
}

/** Records an answer. The server replies with the next card, which replaces the session at once. */
export function useAnswer() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (answer: Answer) => unwrap(api.POST('/api/review/answers', { body: answer })),
    onSuccess: (session) => {
      queryClient.setQueryData(sessionKey, session)
      // The Today screen counts the cards waiting and the reviews of the day.
      void queryClient.invalidateQueries({ queryKey: todayKey })
    },
    // E.g. the same card answered from another tab: start again from the server's view of the session.
    onError: () => queryClient.invalidateQueries({ queryKey: sessionKey }),
  })
}
