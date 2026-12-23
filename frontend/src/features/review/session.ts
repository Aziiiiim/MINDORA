import type { ReviewDeck } from './api'

export type SessionDirection = 'FORWARD' | 'REVERSE' | 'BOTH'

export const DIRECTIONS: readonly SessionDirection[] = ['FORWARD', 'REVERSE', 'BOTH']

/** A card as a session shows it: `prompt` first, `answer` once revealed. */
export type SessionCard = {
  cardId: string
  prompt: string
  answer: string
  note: string | null
  /** Shown back first. */
  reversed: boolean
  domainName: string
  deckTitle: string
}

type Random = () => number

/**
 * The cards picked, in random order, each one shown in a single direction. Cards of one-way decks are always
 * shown front first.
 */
export function buildSession(
  decks: readonly ReviewDeck[],
  picked: ReadonlySet<string>,
  direction: SessionDirection,
  random: Random = Math.random,
): SessionCard[] {
  const cards = decks.flatMap((deck) =>
    deck.cards
      .filter((card) => picked.has(card.cardId))
      .map((card) => {
        const reversed = deck.reversible && (direction === 'BOTH' ? random() < 0.5 : direction === 'REVERSE')
        return {
          cardId: card.cardId,
          prompt: reversed ? card.back : card.front,
          answer: reversed ? card.front : card.back,
          note: card.note,
          reversed,
          domainName: deck.domainName,
          deckTitle: deck.deckTitle,
        }
      }),
  )
  return shuffled(cards, random)
}

/** A copy of the items in random order (Fisher–Yates). */
export function shuffled<T>(items: readonly T[], random: Random = Math.random): T[] {
  const result = [...items]
  for (let i = result.length - 1; i > 0; i--) {
    const j = Math.floor(random() * (i + 1))
    ;[result[i], result[j]] = [result[j], result[i]]
  }
  return result
}
