import type { Answer, CardStatus, SessionCard } from './api'

/** Cards are learnt in groups of this size. */
export const GROUP_SIZE = 5
/** How many other cards come before a card not known, then a hard one, is asked again. */
export const NOT_KNOWN_GAP = 2
export const HARD_GAP = 4

/**
 * A session in progress. Its cards are split into groups, worked on in rounds: a new group alone, then
 * every group so far mixed together, then the next group (1, 2, 1+2, 3, 1+2+3…). A round is over once
 * each of its cards has left the queue.
 */
export type Loop = {
  cards: readonly SessionCard[]
  /** Where each card stands now, by card id. */
  statuses: ReadonlyMap<string, CardStatus>
  /** The groups of each round, from 0. */
  rounds: readonly (readonly number[])[]
  round: number
  /** The cards left in this round, the one shown first. Empty once the session is over. */
  queue: readonly QueuedCard[]
  /** Cards not known, or hard, at least once in this session. */
  missed: ReadonlySet<string>
}

/** `needed`: how many "Knew it" in a row the card still takes to leave the round. */
type QueuedCard = { card: SessionCard; needed: number }

type Random = () => number

export function startLoop(cards: readonly SessionCard[], random: Random = Math.random): Loop {
  const loop: Loop = {
    cards,
    statuses: new Map(cards.map((card) => [card.cardId, card.status])),
    rounds: planRounds(Math.ceil(cards.length / GROUP_SIZE)),
    round: 0,
    queue: [],
    missed: new Set(),
  }
  return openRound(loop, 0, random)
}

/** The loop after answering the card shown. */
export function answerCard(loop: Loop, answer: Answer, random: Random = Math.random): Loop {
  const [{ card, needed }, ...queue] = loop.queue
  const statuses = new Map(loop.statuses).set(card.cardId, answer)
  let missed = loop.missed

  if (answer === 'NOT_KNOWN' || answer === 'HARD') {
    missed = new Set(missed).add(card.cardId)
    // Past the end, splice inserts at the end: in a small group the card just comes back sooner.
    queue.splice(answer === 'HARD' ? HARD_GAP : NOT_KNOWN_GAP, 0, { card, needed: neededFor(answer) })
  } else if (answer === 'KNOWN' && needed > 1) {
    queue.push({ card, needed: needed - 1 })
  }

  const next = { ...loop, statuses, missed, queue }
  return queue.length > 0 ? next : openRound(next, loop.round + 1, random, card)
}

/** Leaves the round as it is and moves on to the next one. */
export function skipRound(loop: Loop, random: Random = Math.random): Loop {
  return openRound(loop, loop.round + 1, random, loop.queue[0]?.card)
}

export function endLoop(loop: Loop): Loop {
  return { ...loop, round: loop.rounds.length, queue: [] }
}

/** What the learner had trouble with, except cards since mastered. */
export function troubleCards(loop: Loop): SessionCard[] {
  return loop.cards.filter(({ cardId }) => loop.missed.has(cardId) && loop.statuses.get(cardId) !== 'MASTERED')
}

function planRounds(groupCount: number): number[][] {
  const rounds: number[][] = []
  for (let group = 0; group < groupCount; group++) {
    rounds.push([group])
    if (group > 0) rounds.push(Array.from({ length: group + 1 }, (_, index) => index))
  }
  return rounds
}

/** Opens a round, or the first one after it that still has cards: mastered ones never come back. */
function openRound(loop: Loop, round: number, random: Random, justSeen?: SessionCard): Loop {
  for (let index = round; index < loop.rounds.length; index++) {
    const cards = loop.rounds[index]
      .flatMap((group) => loop.cards.slice(group * GROUP_SIZE, (group + 1) * GROUP_SIZE))
      .filter(({ cardId }) => loop.statuses.get(cardId) !== 'MASTERED')
    if (cards.length === 0) continue
    const order = shuffled(cards, random)
    if (order.length > 1 && order[0].cardId === justSeen?.cardId) order.push(order.shift()!)
    const queue = order.map((card) => ({ card, needed: neededFor(loop.statuses.get(card.cardId)!) }))
    return { ...loop, round: index, queue }
  }
  return endLoop(loop)
}

/** Knowing a card once can be luck when it was new, or not known just before. */
function neededFor(status: CardStatus): number {
  return status === 'NEW' || status === 'NOT_KNOWN' ? 2 : 1
}

/** A copy of the items in random order (Fisher–Yates). */
function shuffled<T>(items: readonly T[], random: Random): T[] {
  const result = [...items]
  for (let i = result.length - 1; i > 0; i--) {
    const j = Math.floor(random() * (i + 1))
    ;[result[i], result[j]] = [result[j], result[i]]
  }
  return result
}
