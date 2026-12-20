import { screen, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { renderPage } from '@/test/render'
import { server } from '@/test/server'
import type { Today } from './api'
import { TodayPage } from './TodayPage'

const today: Today = {
  review: { dueCount: 12, newCount: 5, hasCardNow: true, nextDueAt: null },
  paths: [
    {
      domainSlug: 'bahasa-indonesia',
      domainName: 'Bahasa Indonesia',
      id: 'spoken-indonesian',
      title: 'Spoken Indonesian',
      doneSteps: 1,
      totalSteps: 4,
      next: { type: 'LESSON', id: 'm1-pronouns', title: 'Pronouns', moduleTitle: 'Your first real sentences' },
    },
  ],
  activity: { reviews: 0, practised: 0, reviewSeconds: 0, lessonsCompleted: 0, decksCompleted: 0 },
}

function withToday(data: Today) {
  server.use(http.get('*/api/today', () => HttpResponse.json(data)))
}

describe('TodayPage', () => {
  it('shows what is waiting in review and links to it', async () => {
    withToday(today)

    renderPage(<TodayPage />)

    const review = await screen.findByRole('region', { name: 'Review' })
    expect(review).toHaveTextContent('12 to review')
    expect(review).toHaveTextContent('5 new')
    expect(within(review).getByRole('link', { name: /Start review/ })).toHaveAttribute('href', '/review')
  })

  it('says when everything is reviewed, and when the next card comes', async () => {
    const nextDueAt = new Date(Date.now() + 2 * 86_400_000).toISOString()
    withToday({ ...today, review: { dueCount: 0, newCount: 0, hasCardNow: false, nextDueAt } })

    renderPage(<TodayPage />)

    expect(await screen.findByText(/All caught up/)).toHaveTextContent(/Next card on /)
    expect(screen.queryByRole('link', { name: /review/ })).not.toBeInTheDocument()
  })

  it('links to the next step of each path, with its progress', async () => {
    withToday(today)

    renderPage(<TodayPage />)

    const step = await screen.findByRole('link', { name: /Pronouns/ })
    expect(step).toHaveAttribute('href', '/domains/bahasa-indonesia/lessons/m1-pronouns')
    expect(step).toHaveTextContent('1 of 4 steps')
    expect(within(step).getByRole('progressbar')).toHaveAttribute('aria-valuenow', '1')
  })

  it('sends a deck step to its domain page, where it is marked as done', async () => {
    withToday({
      ...today,
      paths: [{ ...today.paths[0], next: { type: 'DECK', id: 'm1-core', title: 'Core', moduleTitle: 'M1' } }],
    })

    renderPage(<TodayPage />)

    expect(await screen.findByRole('link', { name: /Core/ })).toHaveAttribute('href', '/domains/bahasa-indonesia')
  })

  it('celebrates a finished path', async () => {
    withToday({ ...today, paths: [{ ...today.paths[0], doneSteps: 4, next: null }] })

    renderPage(<TodayPage />)

    expect(await screen.findByText('Path complete')).toBeInTheDocument()
  })

  it('sums up the day', async () => {
    withToday({
      ...today,
      activity: { reviews: 23, practised: 40, reviewSeconds: 700, lessonsCompleted: 1, decksCompleted: 0 },
    })

    renderPage(<TodayPage />)

    const done = await screen.findByRole('region', { name: 'Done today' })
    expect(done).toHaveTextContent('23 cards reviewed')
    expect(done).toHaveTextContent('40 cards practised')
    expect(done).toHaveTextContent('12 min on cards')
    expect(done).toHaveTextContent('1 lesson done')
    expect(done).not.toHaveTextContent('deck')
  })

  it('says when nothing was done yet', async () => {
    withToday(today)

    renderPage(<TodayPage />)

    expect(await screen.findByText('Nothing yet today.')).toBeInTheDocument()
  })
})
