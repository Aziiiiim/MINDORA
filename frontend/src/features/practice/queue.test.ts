import { describe, expect, it } from 'vitest'
import type { PracticeCard } from './api'
import { cardKey, nextQueue, shuffled } from './queue'

const card = (id: string): PracticeCard => ({
  cardId: id,
  direction: 'FORWARD',
  prompt: id,
  answer: id,
  note: null,
  domainName: 'Domain',
  deckTitle: 'Deck',
})
const [a, b, c, d, e] = ['a', 'b', 'c', 'd', 'e'].map(card)
const ids = (cards: PracticeCard[]) => cards.map((one) => one.cardId)

describe('practice queue', () => {
  it('moves on to the next card', () => {
    expect(nextQueue([a, b, c], false, [a, b, c])).toEqual([b, c])
  })

  it('brings a forgotten card back a few cards later', () => {
    expect(ids(nextQueue([a, b, c, d, e], true, [a, b, c, d, e]))).toEqual(['b', 'c', 'd', 'a', 'e'])
  })

  it('brings a forgotten card back at the end of a short round', () => {
    expect(ids(nextQueue([a, b], true, [a, b]))).toEqual(['b', 'a'])
  })

  it('starts a new round with every card once the round is over', () => {
    const queue = nextQueue([c], false, [a, b, c])

    expect(ids(queue).sort()).toEqual(['a', 'b', 'c'])
    expect(cardKey(queue[0])).not.toBe(cardKey(c))
  })

  it('keeps looping on a deck of one card', () => {
    expect(nextQueue([a], false, [a])).toEqual([a])
  })

  it('shuffles without losing or duplicating cards', () => {
    expect(ids(shuffled([a, b, c, d, e])).sort()).toEqual(['a', 'b', 'c', 'd', 'e'])
  })
})
