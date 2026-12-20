import { useId, useState, type FormEvent, type ReactNode } from 'react'
import { ApiError, errorMessage } from '@/api/client'
import { QueryError } from '@/components/QueryError'
import { Button } from '@/components/ui/button'
import { useOpenSession, useSession } from './api'

/** Shows the app once the password has been given on this device, and the password screen until then. */
export function SessionGate({ children }: { children: ReactNode }) {
  const session = useSession()

  if (session.isPending) return null
  if (session.isError) {
    return (
      <main className="mx-auto max-w-sm px-5 py-20">
        <QueryError error={session.error} onRetry={() => session.refetch()} />
      </main>
    )
  }
  return session.data.authenticated ? children : <PasswordScreen />
}

function PasswordScreen() {
  const [password, setPassword] = useState('')
  const open = useOpenSession()
  const id = useId()

  const submit = (event: FormEvent) => {
    event.preventDefault()
    if (password && !open.isPending) open.mutate(password)
  }

  return (
    <main className="mx-auto grid min-h-dvh max-w-sm content-center gap-8 px-5">
      <p className="font-heading text-3xl font-bold tracking-tight">Mindora</p>
      <form onSubmit={submit} className="grid gap-3">
        <label htmlFor={id} className="text-sm text-muted-foreground">
          Password
        </label>
        <input
          id={id}
          type="password"
          autoComplete="current-password"
          autoFocus
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          className="h-12 w-full rounded-lg border bg-card px-3 text-base outline-none focus-visible:ring-3 focus-visible:ring-ring/50"
        />
        <Button type="submit" className="h-12 text-base" disabled={!password || open.isPending}>
          Enter
        </Button>
        {open.isError && (
          <p role="alert" className="text-sm text-destructive">
            {open.error instanceof ApiError && open.error.status === 401 ? 'Wrong password.' : errorMessage(open.error)}
          </p>
        )}
      </form>
    </main>
  )
}
