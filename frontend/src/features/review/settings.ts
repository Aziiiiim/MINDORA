import type { CardStatus, ReviewDeck } from './api'

export type SessionDirection = 'FORWARD' | 'REVERSE' | 'BOTH'
/** The cards a session can draw from. Mastered ones are never drawn. */
export type DrawnStatus = Exclude<CardStatus, 'MASTERED'>

export type SessionSettings = {
  /** Deck keys, as returned by {@link deckKey}. */
  decks: string[]
  statuses: DrawnStatus[]
  direction: SessionDirection
  /** How many cards at most, or null for all of them. */
  count: number | null
}

export const STATUSES: readonly DrawnStatus[] = ['NEW', 'NOT_KNOWN', 'HARD', 'KNOWN']
export const DIRECTIONS: readonly SessionDirection[] = ['FORWARD', 'REVERSE', 'BOTH']
export const COUNTS: readonly (number | null)[] = [5, 10, 20, 50, 100, null]

export const STATUS_LABELS: Record<CardStatus, string> = {
  NEW: 'New',
  NOT_KNOWN: 'Not known',
  HARD: 'Hard',
  KNOWN: 'Known',
  MASTERED: 'Mastered',
}

/** How a deck is named in the page's address and in the API: `<domain slug>/<deck id>`. */
export const deckKey = (deck: ReviewDeck) => `${deck.domainSlug}/${deck.deckId}`

/** How many of the deck's cards have this status. */
export function cardCount({ counts }: ReviewDeck, status: DrawnStatus): number {
  switch (status) {
    case 'NEW':
      return counts.unseen
    case 'NOT_KNOWN':
      return counts.notKnown
    case 'HARD':
      return counts.hard
    case 'KNOWN':
      return counts.known
  }
}

/** The address of a session, which holds all its settings. */
export function sessionPath({ decks, statuses, direction, count }: SessionSettings): string {
  const params = new URLSearchParams([
    ...decks.map((deck) => ['deck', deck]),
    ...statuses.map((status) => ['status', status]),
    ['direction', direction],
  ])
  if (count !== null) params.set('count', String(count))
  return `/review/session?${params}`
}

/** The settings in a session's address. Whatever is missing or unknown takes its default. */
export function parseSettings(params: URLSearchParams): SessionSettings {
  const statuses = STATUSES.filter((status) => params.getAll('status').includes(status))
  const count = Number(params.get('count'))
  return {
    decks: params.getAll('deck'),
    statuses: statuses.length > 0 ? statuses : [...STATUSES],
    direction: DIRECTIONS.find((direction) => direction === params.get('direction')) ?? 'FORWARD',
    count: Number.isInteger(count) && count > 0 ? count : null,
  }
}
