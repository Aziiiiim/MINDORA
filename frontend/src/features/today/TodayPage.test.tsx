import { screen, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { renderPage } from '@/test/render'
import { server } from '@/test/server'
import type { Today } from './api'
import { TodayPage } from './TodayPage'

const today: Today = {
  review: { unseen: 5, notKnown: 12, hard: 0, known: 30, mastered: 0 },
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
  activity: { reviews: 0, reviewSeconds: 0, lessonsCompleted: 0, decksCompleted: 0 },
}

function withToday(data: Today) {
  server.use(http.get('*/api/today', () => HttpResponse.json(data)))
}

describe('TodayPage', () => {
  it('shows where the started decks stand and links to review', async () => {
    withToday(today)

    renderPage(<TodayPage />)

    const review = await screen.findByRole('region', { name: 'Your cards' })
    expect(review).toHaveTextContent('12 not known')
    expect(review).toHaveTextContent('30 known')
    expect(review).toHaveTextContent('5 new')
    expect(review).not.toHaveTextContent('hard')
    expect(within(review).getByRole('link', { name: 'Start a session' })).toHaveAttribute('href', '/review')
  })

  it('says how to start when no deck is started', async () => {
    withToday({ ...today, review: { unseen: 0, notKnown: 0, hard: 0, known: 0, mastered: 0 } })

    renderPage(<TodayPage />)

    expect(await screen.findByText(/No deck started yet/)).toBeInTheDocument()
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
      activity: { reviews: 23, reviewSeconds: 700, lessonsCompleted: 1, decksCompleted: 0 },
    })

    renderPage(<TodayPage />)

    const done = await screen.findByRole('region', { name: 'Done today' })
    expect(done).toHaveTextContent('23 cards reviewed')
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
