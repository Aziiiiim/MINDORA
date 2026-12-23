import { ChevronRight } from 'lucide-react'
import { useState, type ReactNode } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { PageHeader } from '@/components/PageHeader'
import { QueryError } from '@/components/QueryError'
import { Button } from '@/components/ui/button'
import { spineColor } from '@/features/domains/domainColor'
import { deckKey, useReviewDecks, type ReviewDeck } from './api'
import { Chip } from './Chip'
import { buildSession, DIRECTIONS, type SessionDirection } from './session'
import type { SessionState } from './SessionPage'
import { textDirection } from '@/lib/arabic'

const DIRECTION_LABELS: Record<SessionDirection, string> = {
  FORWARD: 'Front first',
  REVERSE: 'Back first',
  BOTH: 'Both',
}

export function ReviewPage() {
  const decks = useReviewDecks()

  return (
    <>
      <PageHeader title="Review" />
      {decks.isPending && (
        <p aria-busy="true" className="text-muted-foreground">
          Loading your decks…
        </p>
      )}
      {decks.isError && <QueryError error={decks.error} onRetry={() => decks.refetch()} />}
      {decks.isSuccess &&
        (decks.data.length === 0 ? (
          <p className="max-w-prose text-muted-foreground">
            No cards to review yet. Cards come from the decks of your{' '}
            <Link to="/domains" className="font-semibold text-primary underline underline-offset-4">
              domains
            </Link>
            .
          </p>
        ) : (
          <SessionForm decks={decks.data} />
        ))}
    </>
  )
}

function SessionForm({ decks }: { decks: ReviewDeck[] }) {
  const navigate = useNavigate()
  // A deck's page links here with that deck already chosen.
  const [searchParams] = useSearchParams()
  const [chosenDecks, setChosenDecks] = useState<ReadonlySet<string>>(() => new Set(searchParams.getAll('deck')))
  // Every card of a chosen deck is picked, except those unticked.
  const [unticked, setUnticked] = useState<ReadonlySet<string>>(new Set())
  const [direction, setDirection] = useState<SessionDirection>('FORWARD')

  const sessionDecks = decks.filter((deck) => chosenDecks.has(deckKey(deck)))
  const picked = new Set(
    sessionDecks.flatMap((deck) => deck.cards.map((card) => card.cardId)).filter((id) => !unticked.has(id)),
  )
  const started = decks.filter((deck) => deck.started)
  const notStarted = decks.filter((deck) => !deck.started)

  const toggleDeck = (key: string) => setChosenDecks(toggled(chosenDecks, key))
  const setDeckCards = (deck: ReviewDeck, ticked: boolean) => {
    const next = new Set(unticked)
    deck.cards.forEach((card) => (ticked ? next.delete(card.cardId) : next.add(card.cardId)))
    setUnticked(next)
  }

  return (
    <form
      className="grid gap-8"
      onSubmit={(event) => {
        event.preventDefault()
        if (picked.size === 0) return
        const state: SessionState = { cards: buildSession(sessionDecks, picked, direction) }
        void navigate('/review/session', { state })
      }}
    >
      {started.length > 0 && <DeckList label="Decks" decks={started} chosen={chosenDecks} onToggle={toggleDeck} />}
      {notStarted.length > 0 && (
        <DeckList label="Decks not started yet" decks={notStarted} chosen={chosenDecks} onToggle={toggleDeck} />
      )}

      {sessionDecks.map((deck) => (
        <CardList
          key={deckKey(deck)}
          deck={deck}
          unticked={unticked}
          onToggle={(cardId) => setUnticked(toggled(unticked, cardId))}
          onSetAll={(ticked) => setDeckCards(deck, ticked)}
        />
      ))}

      {sessionDecks.some((deck) => deck.reversible) && (
        <fieldset>
          <legend className="mb-3 text-lg font-semibold">Side shown</legend>
          <div className="flex flex-wrap gap-2">
            {DIRECTIONS.map((value) => (
              <Chip
                key={value}
                type="radio"
                name="direction"
                checked={direction === value}
                onChange={() => setDirection(value)}
              >
                {DIRECTION_LABELS[value]}
              </Chip>
            ))}
          </div>
        </fieldset>
      )}

      {/* Stays in reach above the phone's tab bar, however long the list. */}
      <Button
        type="submit"
        disabled={picked.size === 0}
        className="sticky bottom-[calc(4.5rem+env(safe-area-inset-bottom))] h-12 text-base shadow-lg disabled:bg-muted disabled:text-muted-foreground disabled:opacity-100 md:bottom-6"
      >
        {sessionDecks.length === 0
          ? 'Choose a deck'
          : picked.size === 0
            ? 'Choose a card'
            : `Review ${picked.size} ${picked.size === 1 ? 'card' : 'cards'}`}
      </Button>
    </form>
  )
}

type DeckListProps = {
  label: string
  decks: ReviewDeck[]
  chosen: ReadonlySet<string>
  onToggle: (key: string) => void
}

function DeckList({ label, decks, chosen, onToggle }: DeckListProps) {
  return (
    <fieldset>
      <legend className="mb-3 text-lg font-semibold">{label}</legend>
      <ul className="grid gap-3">
        {decks.map((deck) => {
          const key = deckKey(deck)
          return (
            <li
              key={key}
              className="relative flex overflow-hidden rounded-r-lg border border-l-0 bg-card pl-2 has-checked:bg-accent/60"
            >
              <span
                aria-hidden
                className="absolute inset-y-0 left-0 w-2"
                style={{ backgroundColor: spineColor(deck.domainSlug) }}
              />
              <label className="flex min-w-0 flex-1 cursor-pointer items-center gap-4 py-3 pl-4 hover:bg-accent/40 has-focus-visible:ring-3 has-focus-visible:ring-ring/50 has-focus-visible:ring-inset">
                <input
                  type="checkbox"
                  checked={chosen.has(key)}
                  onChange={() => onToggle(key)}
                  aria-label={deck.deckTitle}
                  className="size-5 shrink-0 cursor-pointer accent-primary outline-none"
                />
                <span className="grid gap-0.5">
                  <span className="font-semibold">{deck.deckTitle}</span>
                  <span className="text-sm text-muted-foreground">
                    {deck.domainName} · {deck.cards.length} {deck.cards.length === 1 ? 'card' : 'cards'}
                  </span>
                </span>
              </label>
              <Link
                to={`/domains/${deck.domainSlug}/decks/${deck.deckId}`}
                aria-label={`Cards of ${deck.deckTitle}`}
                className="grid w-12 shrink-0 place-items-center rounded-r-lg text-muted-foreground outline-none hover:bg-accent/40 hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/50 focus-visible:ring-inset"
              >
                <ChevronRight aria-hidden className="size-5" />
              </Link>
            </li>
          )
        })}
      </ul>
    </fieldset>
  )
}

type CardListProps = {
  deck: ReviewDeck
  unticked: ReadonlySet<string>
  onToggle: (cardId: string) => void
  onSetAll: (ticked: boolean) => void
}

/** The cards of a chosen deck, each one with its checkbox. */
function CardList({ deck, unticked, onToggle, onSetAll }: CardListProps) {
  const pickedCount = deck.cards.filter((card) => !unticked.has(card.cardId)).length

  return (
    <fieldset aria-label={`Cards of ${deck.deckTitle}`}>
      <div className="mb-3 flex flex-wrap items-baseline justify-between gap-x-4 gap-y-1">
        <h2 className="text-lg font-semibold">
          {deck.deckTitle}{' '}
          <span className="font-normal text-muted-foreground tabular-nums">
            {pickedCount}/{deck.cards.length}
          </span>
        </h2>
        <div className="flex gap-1">
          <SmallButton onClick={() => onSetAll(true)} disabled={pickedCount === deck.cards.length}>
            All
          </SmallButton>
          <SmallButton onClick={() => onSetAll(false)} disabled={pickedCount === 0}>
            None
          </SmallButton>
        </div>
      </div>
      <ul className="grid divide-y rounded-lg border bg-card">
        {deck.cards.map((card) => (
          <li key={card.cardId}>
            <label className="flex cursor-pointer items-center gap-4 px-4 py-3 hover:bg-accent/40 has-focus-visible:ring-3 has-focus-visible:ring-ring/50 has-focus-visible:ring-inset">
              <input
                type="checkbox"
                checked={!unticked.has(card.cardId)}
                onChange={() => onToggle(card.cardId)}
                aria-label={card.front}
                className="size-5 shrink-0 cursor-pointer accent-primary outline-none"
              />
              <span className="grid min-w-0 gap-0.5">
                <span {...textDirection(card.front)} className="font-semibold">
                  {card.front}
                </span>
                <span {...textDirection(card.back)} className="text-sm text-muted-foreground">
                  {card.back}
                </span>
              </span>
            </label>
          </li>
        ))}
      </ul>
    </fieldset>
  )
}

function SmallButton({ children, ...props }: { children: ReactNode; onClick: () => void; disabled: boolean }) {
  return (
    <Button type="button" variant="ghost" className="h-11 px-3 text-muted-foreground" {...props}>
      {children}
    </Button>
  )
}

function toggled<T>(set: ReadonlySet<T>, value: T): ReadonlySet<T> {
  const next = new Set(set)
  if (!next.delete(value)) next.add(value)
  return next
}
