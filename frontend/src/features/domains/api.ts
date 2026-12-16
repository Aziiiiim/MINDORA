import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, unwrap } from '@/api/client'
import type { components } from '@/api/schema'

export type LearningDomain = components['schemas']['LearningDomainResponse']
export type CreateLearningDomain = components['schemas']['CreateLearningDomainRequest']

const domainsKey = ['domains'] as const

export function useDomains() {
  return useQuery({
    queryKey: domainsKey,
    queryFn: () => unwrap(api.GET('/api/domains')),
  })
}

export function useCreateDomain() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (body: CreateLearningDomain) => unwrap(api.POST('/api/domains', { body })),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: domainsKey }),
  })
}
