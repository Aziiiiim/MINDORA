import { QueryClientProvider, useQuery } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { api, unwrap } from '@/api/client'
import { createQueryClient } from '@/app/queryClient'
import { server } from '@/test/server'
import { SessionGate } from './SessionGate'

function fakeServer(authenticated: boolean) {
  let signedIn = authenticated
  server.use(
    http.get('*/api/session', () => HttpResponse.json({ authenticated: signedIn })),
    http.post('*/api/session', async ({ request }) => {
      const { password } = (await request.json()) as { password: string }
      if (password !== 'admin!') {
        return HttpResponse.json({ status: 401, detail: 'Wrong password.' }, { status: 401 })
      }
      signedIn = true
      return new HttpResponse(null, { status: 204 })
    }),
    http.get('*/api/today', () =>
      signedIn
        ? HttpResponse.json({ ok: true })
        : HttpResponse.json({ status: 401, detail: 'Enter the password to use Mindora.' }, { status: 401 }),
    ),
  )
  return { signOut: () => (signedIn = false) }
}

/** Stands for the app: any page that loads data. */
function Page() {
  const today = useQuery({ queryKey: ['today'], queryFn: () => unwrap(api.GET('/api/today')) })
  return <p>{today.isSuccess ? 'The app' : 'Loading'}</p>
}

function renderGate() {
  const queryClient = createQueryClient()
  queryClient.setDefaultOptions({ queries: { retry: false } })
  render(
    <QueryClientProvider client={queryClient}>
      <SessionGate>
        <Page />
      </SessionGate>
    </QueryClientProvider>,
  )
  return queryClient
}

describe('SessionGate', () => {
  it('shows the app on a device that already gave the password', async () => {
    fakeServer(true)
    renderGate()

    expect(await screen.findByText('The app')).toBeInTheDocument()
  })

  it('asks for the password, then shows the app', async () => {
    fakeServer(false)
    const user = userEvent.setup()
    renderGate()

    await user.type(await screen.findByLabelText('Password'), 'admin!')
    await user.click(screen.getByRole('button', { name: 'Enter' }))

    expect(await screen.findByText('The app')).toBeInTheDocument()
  })

  it('says when the password is wrong', async () => {
    fakeServer(false)
    const user = userEvent.setup()
    renderGate()

    await user.type(await screen.findByLabelText('Password'), 'admin')
    await user.click(screen.getByRole('button', { name: 'Enter' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Wrong password.')
    expect(screen.queryByText('The app')).not.toBeInTheDocument()
  })

  it('asks again when the server no longer accepts the session', async () => {
    const fake = fakeServer(true)
    const queryClient = renderGate()
    await screen.findByText('The app')

    fake.signOut()
    await queryClient.refetchQueries({ queryKey: ['today'] })

    expect(await screen.findByLabelText('Password')).toBeInTheDocument()
  })
})
