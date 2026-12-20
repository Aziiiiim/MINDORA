import { MutationCache, QueryCache, QueryClient } from '@tanstack/react-query'
import { ApiError } from '@/api/client'
import { sessionKey } from '@/features/session/api'

/**
 * The app's query cache. A 401 from any request means the session is gone (e.g. the password was
 * changed): the password screen comes back.
 */
export function createQueryClient() {
  const queryClient: QueryClient = new QueryClient({
    queryCache: new QueryCache({ onError: (error) => signOutOn401(error) }),
    mutationCache: new MutationCache({ onError: (error) => signOutOn401(error) }),
  })

  function signOutOn401(error: unknown) {
    if (error instanceof ApiError && error.status === 401) {
      queryClient.setQueryData(sessionKey, { authenticated: false })
    }
  }

  return queryClient
}
