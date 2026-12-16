import { describe, expect, it } from 'vitest'
import type { LearningDomainDetail } from './api'
import { nextLesson } from './path'

const lesson = (id: string) => ({ type: 'LESSON' as const, id, title: id, cardCount: null })
const deck = (id: string) => ({ type: 'DECK' as const, id, title: id, cardCount: 3 })

const domain: LearningDomainDetail = {
  slug: 'example',
  name: 'Example',
  description: null,
  paths: [
    {
      id: 'path',
      title: 'Path',
      description: null,
      modules: [
        { id: 'm1', title: 'One', steps: [lesson('a'), deck('d1')] },
        { id: 'm2', title: 'Two', steps: [deck('d2'), lesson('b')] },
      ],
    },
  ],
}

describe('nextLesson', () => {
  it('skips decks and crosses module boundaries', () => {
    expect(nextLesson(domain, 'a')?.id).toBe('b')
  })

  it('returns nothing after the last lesson, or for a lesson outside the path', () => {
    expect(nextLesson(domain, 'b')).toBeUndefined()
    expect(nextLesson(domain, 'unknown')).toBeUndefined()
  })
})
