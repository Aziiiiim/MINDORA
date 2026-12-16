import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { server } from '@/test/server'
import { renderPage } from '@/test/render'
import type { LearningDomain } from './api'
import { DomainsPage } from './DomainsPage'

const bahasa: LearningDomain = {
  slug: 'bahasa-indonesia',
  name: 'Bahasa Indonesia',
  description: 'Spoken, everyday Indonesian',
}

function domainsApiReturns(domains: LearningDomain[]) {
  server.use(http.get('*/api/domains', () => HttpResponse.json(domains)))
}

describe('DomainsPage', () => {
  it('lists the domains, each linking to its page', async () => {
    domainsApiReturns([bahasa, { slug: 'software-engineering', name: 'Software Engineering', description: null }])

    renderPage(<DomainsPage />)

    const shelf = await screen.findByRole('list', { name: 'Your domains' })
    const links = within(shelf).getAllByRole('link')
    expect(links.map((link) => link.getAttribute('href'))).toEqual([
      '/domains/bahasa-indonesia',
      '/domains/software-engineering',
    ])
    expect(links[0]).toHaveTextContent('Bahasa Indonesia')
    expect(links[0]).toHaveTextContent('Spoken, everyday Indonesian')
  })

  it('explains where domains come from when there is none', async () => {
    domainsApiReturns([])

    renderPage(<DomainsPage />)

    expect(await screen.findByText(/They come from the content repository/)).toBeInTheDocument()
  })

  it('offers no way to create a domain in the app', async () => {
    domainsApiReturns([bahasa])

    renderPage(<DomainsPage />)

    await screen.findByRole('list', { name: 'Your domains' })
    expect(screen.queryByRole('button', { name: /add/i })).not.toBeInTheDocument()
  })

  it('tells the user when the server cannot be reached, and lets them retry', async () => {
    server.use(http.get('*/api/domains', () => HttpResponse.error()))
    const user = userEvent.setup()
    renderPage(<DomainsPage />)

    expect(await screen.findByRole('alert')).toHaveTextContent(/can’t reach the server/)

    domainsApiReturns([bahasa])
    await user.click(screen.getByRole('button', { name: 'Try again' }))

    expect(await screen.findByRole('link', { name: /Bahasa Indonesia/ })).toBeInTheDocument()
  })
})
