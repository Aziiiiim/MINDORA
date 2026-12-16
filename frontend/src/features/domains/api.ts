import { useQuery } from '@tanstack/react-query'
import { api, unwrap } from '@/api/client'
import type { components } from '@/api/schema'

export type LearningDomain = components['schemas']['LearningDomainResponse']
export type LearningDomainDetail = components['schemas']['LearningDomainDetailResponse']
export type PathStep = components['schemas']['PathStepResponse']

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
