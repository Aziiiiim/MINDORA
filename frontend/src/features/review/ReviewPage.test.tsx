import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { server } from '@/test/server'
import { renderPage } from '@/test/render'
import type { Answer, ReviewCard, ReviewSession } from './api'
import { ReviewPage } from './ReviewPage'

const terimaKasih: ReviewCard = {
  cardId: '7d0b6f4e-0000-4000-8000-000000000001',
  direction: 'FORWARD',
  prompt: 'Terima kasih.',
  answer: 'Merci.',
  note: 'Réponse : sama-sama.',
  isNew: true,
  domainName: 'Bahasa Indonesia',
  deckTitle: 'First sentences',
  intervals: { again: 60, hard: 330, good: 600, easy: 8 * 86_400 },
}

const session = (card: ReviewCard | null, overrides: Partial<ReviewSession> = {}): ReviewSession => ({
  card,
  dueCount: 0,
  newCount: 2,
  nextDueAt: null,
  ...overrides,
})

function serveSession(initial: ReviewSession, afterAnswer: ReviewSession) {
  const answers: Answer[] = []
  server.use(
    http.get('*/api/review/session', () => HttpResponse.json(initial)),
    http.post('*/api/review/answers', async ({ request }) => {
      answers.push((await request.json()) as Answer)
      return HttpResponse.json(afterAnswer)
    }),
  )
  return answers
}

describe('ReviewPage', () => {
  it('shows the prompt, then the answer and what each rating would do', async () => {
    serveSession(session(terimaKasih), session(null))
    const user = userEvent.setup()
    renderPage(<ReviewPage />)

    expect(await screen.findByText('Terima kasih.')).toBeInTheDocument()
    expect(screen.queryByText('Merci.')).not.toBeInTheDocument()
    expect(screen.getByText('New')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Show answer' }))

    expect(screen.getByText('Merci.')).toBeInTheDocument()
    expect(screen.getByText('Réponse : sama-sama.')).toBeInTheDocument()
    const ratings = within(screen.getByRole('group', { name: 'How well did you remember?' }))
    expect(ratings.getAllByRole('button').map((button) => button.textContent)).toEqual([
      'Again1m',
      'Hard6m',
      'Good10m',
      'Easy8d',
    ])
  })

  it('sends the answer and moves on to the next card', async () => {
    const next: ReviewCard = { ...terimaKasih, cardId: '7d0b6f4e-0000-4000-8000-000000000002', prompt: 'Selamat pagi.' }
    const answers = serveSession(session(terimaKasih), session(next, { newCount: 1 }))
    const user = userEvent.setup()
    renderPage(<ReviewPage />)

    await user.click(await screen.findByRole('button', { name: 'Show answer' }))
    await user.click(screen.getByRole('button', { name: /Good/ }))

    expect(await screen.findByText('Selamat pagi.')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Show answer' })).toBeInTheDocument()
    expect(answers).toHaveLength(1)
    expect(answers[0]).toMatchObject({ cardId: terimaKasih.cardId, direction: 'FORWARD', rating: 'GOOD' })
    expect(answers[0].durationMs).toBeGreaterThanOrEqual(0)
  })

  it('works from the keyboard: Space turns the card over, 1 to 4 answer', async () => {
    const answers = serveSession(session(terimaKasih), session(null, { nextDueAt: new Date().toISOString() }))
    const user = userEvent.setup()
    renderPage(<ReviewPage />)
    await screen.findByText('Terima kasih.')

    await user.keyboard('1')
    expect(answers).toHaveLength(0)

    await user.keyboard(' ')
    expect(screen.getByText('Merci.')).toBeInTheDocument()

    await user.keyboard('4')
    expect(await screen.findByText('You’re done for now.')).toBeInTheDocument()
    expect(answers[0].rating).toBe('EASY')
  })

  it('marks cards reviewed the other way round', async () => {
    serveSession(session({ ...terimaKasih, direction: 'REVERSE', prompt: 'Merci.', answer: 'Terima kasih.' }), session(null))
    renderPage(<ReviewPage />)

    expect(await screen.findByText('Other way round')).toBeInTheDocument()
  })

  it('says when the next card is due once the session is over', async () => {
    const inTwelveMinutes = new Date(Date.now() + 12 * 60_000).toISOString()
    serveSession(session(null, { nextDueAt: inTwelveMinutes, newCount: 0 }), session(null))
    renderPage(<ReviewPage />)

    expect(await screen.findByText('You’re done for now.')).toBeInTheDocument()
    expect(screen.getByText(/due in 12 minutes/)).toBeInTheDocument()
  })

  it('explains where cards come from when there are none', async () => {
    serveSession(session(null, { newCount: 0 }), session(null))
    renderPage(<ReviewPage />)

    expect(await screen.findByText(/No cards to review yet/)).toBeInTheDocument()
  })

  it('keeps the card and explains when the answer cannot be saved', async () => {
    serveSession(session(terimaKasih), session(null))
    server.use(
      http.post('*/api/review/answers', () =>
        HttpResponse.json({ status: 500, detail: 'Database unavailable.' }, { status: 500 }),
      ),
    )
    const user = userEvent.setup()
    renderPage(<ReviewPage />)

    await user.click(await screen.findByRole('button', { name: 'Show answer' }))
    await user.click(screen.getByRole('button', { name: /Again/ }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Database unavailable.')
    expect(screen.getByText('Terima kasih.')).toBeInTheDocument()
  })
})
