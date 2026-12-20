import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, unwrap } from '@/api/client'

export const sessionKey = ['session']

export function useSession() {
  return useQuery({
    queryKey: sessionKey,
    queryFn: () => unwrap(api.GET('/api/session')),
    staleTime: Infinity,
  })
}

/** Gives the password; the server answers with a session cookie that the browser keeps for a year. */
export function useOpenSession() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (password: string) => unwrap(api.POST('/api/session', { body: { password } })),
    onSuccess: () => {
      queryClient.setQueryData(sessionKey, { authenticated: true })
      // Anything that failed while signed out is loaded again.
      void queryClient.invalidateQueries({ predicate: (query) => query.queryKey[0] !== sessionKey[0] })
    },
  })
}
