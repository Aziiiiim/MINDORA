import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { beforeEach, describe, expect, it } from 'vitest'
import { renderPage } from '@/test/render'
import { server } from '@/test/server'
import type { CaptureRequest, CapturedCard } from './api'
import { CapturePage } from './CapturePage'

let captured: CapturedCard[]
let requests: CaptureRequest[]

describe('CapturePage', () => {
  beforeEach(() => {
    localStorage.clear()
    captured = []
    requests = []
    server.use(
      http.get('*/api/domains', () =>
        HttpResponse.json([
          { slug: 'bahasa-indonesia', name: 'Bahasa Indonesia', description: null },
          { slug: 'java', name: 'Java', description: null },
        ]),
      ),
      http.get('*/api/captures', () => HttpResponse.json(captured)),
      http.post('*/api/captures', async ({ request }) => {
        const body = (await request.json()) as CaptureRequest
        requests.push(body)
        const card: CapturedCard = {
          id: `00000000-0000-0000-0000-00000000000${captured.length + 1}`,
          front: body.front,
          back: body.back,
          note: body.note ?? null,
          domainSlug: body.domainSlug,
          domainName: body.domainSlug,
          capturedAt: new Date().toISOString(),
        }
        captured = [card, ...captured]
        return HttpResponse.json(card, { status: 201 })
      }),
      http.put('*/api/captures/:id', async ({ params, request }) => {
        const body = (await request.json()) as CapturedCard
        captured = captured.map((card) => (card.id === params.id ? { ...card, ...body } : card))
        return HttpResponse.json(captured.find((card) => card.id === params.id))
      }),
      http.delete('*/api/captures/:id', ({ params }) => {
        captured = captured.filter((card) => card.id !== params.id)
        return new HttpResponse(null, { status: 204 })
      }),
    )
  })

  it('adds a card and is ready for the next one', async () => {
    const user = userEvent.setup()
    renderPage(<CapturePage />)

    await user.type(await screen.findByLabelText('Front'), 'Sudah makan?')
    await user.type(screen.getByLabelText('Back'), 'Tu as mangé ?')
    await user.click(screen.getByRole('button', { name: 'Add card' }))

    expect(await screen.findByRole('status')).toHaveTextContent('“Sudah makan?” added')
    expect(requests).toEqual([
      { domainSlug: 'bahasa-indonesia', front: 'Sudah makan?', back: 'Tu as mangé ?', note: null },
    ])
    expect(screen.getByLabelText('Front')).toHaveValue('')
    expect(screen.getByLabelText('Front')).toHaveFocus()
    const recent = await screen.findByRole('region', { name: 'Recently captured' })
    expect(recent).toHaveTextContent('Sudah makan?')
  })

  it('needs both sides', async () => {
    const user = userEvent.setup()
    renderPage(<CapturePage />)

    await user.type(await screen.findByLabelText('Front'), 'Sudah makan?')

    expect(screen.getByRole('button', { name: 'Add card' })).toBeDisabled()
  })

  it('preselects the domain of the last capture', async () => {
    const user = userEvent.setup()
    const first = renderPage(<CapturePage />)

    await user.selectOptions(await screen.findByLabelText('Domain'), 'java')
    await user.type(screen.getByLabelText('Front'), 'record')
    await user.type(screen.getByLabelText('Back'), 'An immutable data carrier')
    await user.click(screen.getByRole('button', { name: 'Add card' }))
    await screen.findByRole('status')
    first.unmount()

    renderPage(<CapturePage />)

    expect(await screen.findByLabelText('Domain')).toHaveValue('java')
  })

  it('fixes a typo and removes a card', async () => {
    captured = [
      {
        id: '00000000-0000-0000-0000-0000000000aa',
        front: 'Terima kasi',
        back: 'Merci',
        note: null,
        domainSlug: 'bahasa-indonesia',
        domainName: 'Bahasa Indonesia',
        capturedAt: '2026-12-20T09:00:00Z',
      },
    ]
    const user = userEvent.setup()
    renderPage(<CapturePage />)

    await user.click(await screen.findByRole('button', { name: 'Edit Terima kasi' }))
    const form = screen.getByRole('form', { name: 'Edit Terima kasi' })
    await user.type(within(form).getByLabelText('Front'), 'h')
    await user.click(within(form).getByRole('button', { name: 'Save' }))
    expect(await screen.findByText('Terima kasih')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Remove Terima kasih' }))
    expect(await screen.findByLabelText('Front')).toBeInTheDocument()
    await expect.poll(() => screen.queryByText('Terima kasih')).toBeNull()
  })
})
