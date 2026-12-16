import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { server } from '@/test/server'
import { renderWithQueryClient } from '@/test/render'
import type { LearningDomain } from './api'
import { DomainsPage } from './DomainsPage'

function domain(name: string, slug: string, description: string | null = null): LearningDomain {
  return { id: crypto.randomUUID(), slug, name, description, createdAt: '2026-12-17T10:00:00Z' }
}

/** An in-memory stand-in for the backend's /api/domains endpoints. */
function fakeDomainsApi(initial: LearningDomain[] = []) {
  const domains = [...initial]
  server.use(
    http.get('*/api/domains', () => HttpResponse.json(domains)),
    http.post('*/api/domains', async ({ request }) => {
      const body = (await request.json()) as { name: string; description?: string }
      const slug = body.name.trim().toLowerCase().replaceAll(/\s+/g, '-')
      if (domains.some((d) => d.slug === slug)) {
        return HttpResponse.json(
          { status: 409, title: 'Conflict', detail: `A learning domain with slug '${slug}' already exists.` },
          { status: 409 },
        )
      }
      const created = domain(body.name.trim(), slug, body.description || null)
      domains.push(created)
      return HttpResponse.json(created, { status: 201 })
    }),
  )
}

describe('DomainsPage', () => {
  it('lists the domains with their descriptions', async () => {
    fakeDomainsApi([
      domain('Bahasa Indonesia', 'bahasa-indonesia', 'Indonesian language'),
      domain('Software Engineering', 'software-engineering'),
    ])

    renderWithQueryClient(<DomainsPage />)

    const shelf = await screen.findByRole('list', { name: 'Your domains' })
    const names = within(shelf).getAllByRole('heading').map((heading) => heading.textContent)
    expect(names).toEqual(['Bahasa Indonesia', 'Software Engineering'])
    expect(within(shelf).getByText('Indonesian language')).toBeInTheDocument()
  })

  it('invites to add a first domain when there is none', async () => {
    fakeDomainsApi()

    renderWithQueryClient(<DomainsPage />)

    expect(await screen.findByText(/No domains yet/)).toBeInTheDocument()
  })

  it('adds a domain and shows it in the list', async () => {
    fakeDomainsApi()
    const user = userEvent.setup()
    renderWithQueryClient(<DomainsPage />)
    await screen.findByText(/No domains yet/)

    await user.click(screen.getByRole('button', { name: 'Add domain' }))
    const dialog = await screen.findByRole('dialog', { name: 'Add a domain' })
    await user.type(within(dialog).getByLabelText('Name'), 'Bahasa Indonesia')
    await user.type(within(dialog).getByLabelText(/Description/), 'Indonesian language')
    await user.click(within(dialog).getByRole('button', { name: 'Add domain' }))

    const shelf = await screen.findByRole('list', { name: 'Your domains' })
    expect(within(shelf).getByRole('heading', { name: 'Bahasa Indonesia' })).toBeInTheDocument()
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  it('explains why a domain cannot be added and keeps the dialog open', async () => {
    fakeDomainsApi([domain('Bahasa Indonesia', 'bahasa-indonesia')])
    const user = userEvent.setup()
    renderWithQueryClient(<DomainsPage />)
    await screen.findByRole('list', { name: 'Your domains' })

    await user.click(screen.getByRole('button', { name: 'Add domain' }))
    const dialog = await screen.findByRole('dialog', { name: 'Add a domain' })
    await user.type(within(dialog).getByLabelText('Name'), 'Bahasa Indonesia')
    await user.click(within(dialog).getByRole('button', { name: 'Add domain' }))

    expect(await within(dialog).findByRole('alert')).toHaveTextContent(
      "A learning domain with slug 'bahasa-indonesia' already exists.",
    )
    expect(screen.getByRole('dialog')).toBeInTheDocument()
  })

  it('tells the user when the server cannot be reached, and lets them retry', async () => {
    server.use(http.get('*/api/domains', () => HttpResponse.error()))
    const user = userEvent.setup()
    renderWithQueryClient(<DomainsPage />)

    expect(await screen.findByRole('alert')).toHaveTextContent(/can’t reach the server/)

    fakeDomainsApi([domain('Bahasa Indonesia', 'bahasa-indonesia')])
    await user.click(screen.getByRole('button', { name: 'Try again' }))

    expect(await screen.findByRole('heading', { name: 'Bahasa Indonesia' })).toBeInTheDocument()
  })
})
