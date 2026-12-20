import { useQuery } from '@tanstack/react-query'
import { api, unwrap } from '@/api/client'
import type { components } from '@/api/schema'

export type Today = components['schemas']['TodayResponse']
export type PathStanding = components['schemas']['PathResponse']
export type DayActivity = components['schemas']['ActivityResponse']

export const todayKey = ['today']

export function useToday() {
  return useQuery({
    queryKey: todayKey,
    queryFn: () => unwrap(api.GET('/api/today')),
  })
}
