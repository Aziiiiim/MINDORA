import { describe, expect, it } from 'vitest'
import type { Answer, CardStatus, SessionCard } from './api'
import { answerCard, endLoop, skipRound, startLoop, troubleCards, type Loop } from './loop'

function cards(count: number, status: CardStatus = 'KNOWN'): SessionCard[] {
  return Array.from({ length: count }, (_, index) => ({
    cardId: String(index),
    direction: 'FORWARD',
    prompt: `prompt ${index}`,
    answer: `answer ${index}`,
    note: null,
    status,
    domainName: 'Bahasa Indonesia',
    deckTitle: 'First sentences',
  }))
}

const shown = (loop: Loop) => loop.queue[0].card.cardId
const queued = (loop: Loop) => loop.queue.map(({ card }) => card.cardId)
const sortedNumbers = (ids: string[]) => ids.map(Number).sort((a, b) => a - b)
const isOver = (loop: Loop) => loop.queue.length === 0

/** Gives the same answer until the current round ends. */
function finishRound(loop: Loop, answer: Answer = 'KNOWN'): Loop {
  let next = loop
  while (!isOver(next) && next.round === loop.round) next = answerCard(next, answer)
  return next
}

describe('review loop', () => {
  it('works on one group, then the next, then both mixed, and so on', () => {
    const played: number[][] = []
    let loop = startLoop(cards(15))
    while (!isOver(loop)) {
      played.push(sortedNumbers(queued(loop)))
      loop = finishRound(loop)
    }

    const range = (from: number, to: number) => Array.from({ length: to - from }, (_, index) => from + index)
    expect(played).toEqual([range(0, 5), range(5, 10), range(0, 10), range(10, 15), range(0, 15)])
  })

  it('brings a card not known back very soon, and a hard one a bit later', () => {
    const loop = startLoop(cards(5))
    const card = shown(loop)

    expect(queued(answerCard(loop, 'NOT_KNOWN')).indexOf(card)).toBe(2)
    expect(queued(answerCard(loop, 'HARD')).indexOf(card)).toBe(4)
  })

  it('lets a known card go at once', () => {
    const loop = startLoop(cards(5))

    expect(queued(answerCard(loop, 'KNOWN'))).not.toContain(shown(loop))
  })

  it.each(['NEW', 'NOT_KNOWN'] as const)('asks for two in a row when the card is %s', (status) => {
    let loop = startLoop(cards(1, status))

    loop = answerCard(loop, 'KNOWN')
    expect(isOver(loop)).toBe(false)
    loop = answerCard(loop, 'NOT_KNOWN')
    loop = answerCard(loop, 'KNOWN')
    expect(isOver(loop)).toBe(false)
    expect(isOver(answerCard(loop, 'KNOWN'))).toBe(true)
  })

  it('never shows a mastered card again', () => {
    let loop = startLoop(cards(10))
    const mastered = shown(loop)
    loop = answerCard(loop, 'MASTERED')

    while (!isOver(loop)) {
      expect(queued(loop)).not.toContain(mastered)
      loop = answerCard(loop, 'KNOWN')
    }
  })

  it('ends when every card is mastered', () => {
    const afterFirstGroup = finishRound(startLoop(cards(10)), 'MASTERED')

    expect(isOver(finishRound(afterFirstGroup, 'MASTERED'))).toBe(true)
  })

  it('moves on to the next group on request', () => {
    const loop = skipRound(startLoop(cards(10)))

    expect(sortedNumbers(queued(loop))).toEqual([5, 6, 7, 8, 9])
  })

  it('does not show the same card twice in a row from one round to the next', () => {
    for (let i = 0; i < 50; i++) {
      const loop = skipRound(startLoop(cards(6)))
      expect(shown(answerCard(loop, 'KNOWN'))).not.toBe(shown(loop))
    }
  })

  it('remembers what gave trouble, except what is mastered since', () => {
    let loop = startLoop(cards(2, 'HARD'))
    loop = answerCard(loop, 'NOT_KNOWN')
    loop = answerCard(loop, 'HARD')
    loop = answerCard(loop, 'KNOWN')
    expect(troubleCards(loop)).toHaveLength(2)

    const mastered = shown(loop)
    loop = endLoop(answerCard(loop, 'MASTERED'))
    expect(troubleCards(loop)).toHaveLength(1)
    expect(troubleCards(loop)[0].cardId).not.toBe(mastered)
  })
})
