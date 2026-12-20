import type { PracticeCard } from './api'

/** A card practised again after an "Again" comes back after this many other cards. */
export const AGAIN_GAP = 3

export const cardKey = (card: PracticeCard) => `${card.cardId}-${card.direction}`

/** A copy of the cards in random order (Fisher–Yates). */
export function shuffled<T>(items: readonly T[], random: () => number = Math.random): T[] {
  const result = [...items]
  for (let i = result.length - 1; i > 0; i--) {
    const j = Math.floor(random() * (i + 1))
    ;[result[i], result[j]] = [result[j], result[i]]
  }
  return result
}

/**
 * The queue after answering its first card. A forgotten card comes back a few cards later. When the
 * round is over, a new one starts with every card, reshuffled, and never with the card just seen.
 */
export function nextQueue(
  queue: readonly PracticeCard[],
  forgotten: boolean,
  allCards: readonly PracticeCard[],
  random: () => number = Math.random,
): { queue: PracticeCard[]; newRound: boolean } {
  const [current, ...rest] = queue
  if (forgotten) {
    rest.splice(Math.min(AGAIN_GAP, rest.length), 0, current)
  }
  if (rest.length > 0) {
    return { queue: rest, newRound: false }
  }
  const round = shuffled(allCards, random)
  if (round.length > 1 && cardKey(round[0]) === cardKey(current)) {
    round.push(round.shift()!)
  }
  return { queue: round, newRound: true }
}
