import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, unwrap } from '@/api/client'
import type { components } from '@/api/schema'
import { todayKey } from '@/features/today/api'

export type LearningDomain = components['schemas']['LearningDomainResponse']
export type LearningDomainDetail = components['schemas']['LearningDomainDetailResponse']
export type PathStep = components['schemas']['PathStepResponse']
export type Lesson = components['schemas']['LessonResponse']
export type DomainProgress = components['schemas']['DomainProgressResponse']

/** Domains are read-only here: they come from the content repository, imported by the backend. */
export function useDomains() {
  return useQuery({
    queryKey: ['domains'],
    queryFn: () => unwrap(api.GET('/api/domains')),
  })
}

export function useDomain(slug: string) {
  return useQuery({
    queryKey: ['domains', slug],
    queryFn: () => unwrap(api.GET('/api/domains/{slug}', { params: { path: { slug } } })),
  })
}

export function useLesson(slug: string, lessonId: string) {
  return useQuery({
    queryKey: ['domains', slug, 'lessons', lessonId],
    queryFn: () =>
      unwrap(api.GET('/api/domains/{slug}/lessons/{lessonId}', { params: { path: { slug, lessonId } } })),
  })
}

const progressKey = (slug: string) => ['progress', slug]

export function useProgress(slug: string) {
  return useQuery({
    queryKey: progressKey(slug),
    queryFn: () => unwrap(api.GET('/api/domains/{slug}/progress', { params: { path: { slug } } })),
  })
}

export type StepKind = 'lesson' | 'deck'

/**
 * Marks a lesson or a deck as done or not done. The change shows at once and is rolled back if the
 * server refuses it. A deck marked as done keeps being reviewed: it only moves the path on.
 */
export function useSetDone(slug: string, kind: StepKind, id: string) {
  const queryClient = useQueryClient()
  const key = progressKey(slug)
  const field = kind === 'lesson' ? 'completedLessons' : 'completedDecks'

  return useMutation({
    mutationFn: async (done: boolean) => {
      if (kind === 'lesson') {
        const params = { params: { path: { slug, lessonId: id } } }
        await unwrap(
          done
            ? api.PUT('/api/domains/{slug}/lessons/{lessonId}/completion', params)
            : api.DELETE('/api/domains/{slug}/lessons/{lessonId}/completion', params),
        )
      } else {
        const params = { params: { path: { slug, deckId: id } } }
        await unwrap(
          done
            ? api.PUT('/api/domains/{slug}/decks/{deckId}/completion', params)
            : api.DELETE('/api/domains/{slug}/decks/{deckId}/completion', params),
        )
      }
    },
    onMutate: async (done) => {
      await queryClient.cancelQueries({ queryKey: key })
      const previous = queryClient.getQueryData<DomainProgress>(key)
      if (previous) {
        const others = previous[field].filter((other) => other !== id)
        queryClient.setQueryData<DomainProgress>(key, { ...previous, [field]: done ? [...others, id] : others })
      }
      return { previous }
    },
    onError: (_error, _done, context) => {
      if (context?.previous) queryClient.setQueryData(key, context.previous)
    },
    onSettled: () => {
      void queryClient.invalidateQueries({ queryKey: key })
      // The Today screen shows the next step of each path.
      void queryClient.invalidateQueries({ queryKey: todayKey })
    },
  })
}
