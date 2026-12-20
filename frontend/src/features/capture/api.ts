import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, unwrap } from '@/api/client'
import type { components } from '@/api/schema'
import { todayKey } from '@/features/today/api'

export type CapturedCard = components['schemas']['CapturedCardResponse']
export type CaptureRequest = components['schemas']['CaptureRequest']
export type CardText = components['schemas']['CardTextRequest']

const capturesKey = ['captures']

/** A captured card changes what is waiting in review. */
function useRefreshAfterChange() {
  const queryClient = useQueryClient()
  return () => {
    void queryClient.invalidateQueries({ queryKey: capturesKey })
    void queryClient.invalidateQueries({ queryKey: ['review'] })
    void queryClient.invalidateQueries({ queryKey: todayKey })
  }
}

export function useRecentCaptures() {
  return useQuery({
    queryKey: capturesKey,
    queryFn: () => unwrap(api.GET('/api/captures')),
  })
}

export function useCapture() {
  const refresh = useRefreshAfterChange()
  return useMutation({
    mutationFn: (card: CaptureRequest) => unwrap(api.POST('/api/captures', { body: card })),
    onSettled: refresh,
  })
}

export function useEditCapture() {
  const refresh = useRefreshAfterChange()
  return useMutation({
    mutationFn: ({ id, ...card }: CardText & { id: string }) =>
      unwrap(api.PUT('/api/captures/{id}', { params: { path: { id } }, body: card })),
    onSettled: refresh,
  })
}

export function useRemoveCapture() {
  const refresh = useRefreshAfterChange()
  return useMutation({
    mutationFn: (id: string) => unwrap(api.DELETE('/api/captures/{id}', { params: { path: { id } } })),
    onSettled: refresh,
  })
}
