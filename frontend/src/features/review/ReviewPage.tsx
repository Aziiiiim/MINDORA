import { ChevronRight } from 'lucide-react'
import { useState, type ReactNode } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { PageHeader } from '@/components/PageHeader'
import { QueryError } from '@/components/QueryError'
import { Button } from '@/components/ui/button'
import { spineColor } from '@/features/domains/domainColor'
import { useReviewDecks, type ReviewDeck } from './api'
import { Chip } from './Chip'
import {
  cardCount,
  COUNTS,
  deckKey,
  DIRECTIONS,
  sessionPath,
  STATUS_LABELS,
  STATUSES,
  type DrawnStatus,
  type SessionDirection,
} from './settings'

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
  const [chosenStatuses, setChosenStatuses] = useState<ReadonlySet<DrawnStatus>>(new Set(STATUSES))
  const [count, setCount] = useState<number | null>(10)
  const [direction, setDirection] = useState<SessionDirection>('FORWARD')

  const statuses = STATUSES.filter((status) => chosenStatuses.has(status))
  const sessionDecks = decks.filter((deck) => chosenDecks.has(deckKey(deck)))
  const matching = sessionDecks
    .flatMap((deck) => statuses.map((status) => cardCount(deck, status)))
    .reduce((total, cards) => total + cards, 0)
  const drawn = Math.min(count ?? matching, matching)

  const started = decks.filter((deck) => deck.started)
  const notStarted = decks.filter((deck) => !deck.started)
  const toggleDeck = (key: string) => setChosenDecks(toggled(chosenDecks, key))

  return (
    <form
      className="grid gap-8"
      onSubmit={(event) => {
        event.preventDefault()
        if (drawn === 0) return
        void navigate(sessionPath({ decks: sessionDecks.map(deckKey), statuses, direction, count }))
      }}
    >
      {started.length > 0 && <DeckList label="Decks" decks={started} chosen={chosenDecks} onToggle={toggleDeck} />}
      {notStarted.length > 0 && (
        <DeckList label="Decks not started yet" decks={notStarted} chosen={chosenDecks} onToggle={toggleDeck} />
      )}

      <Choices label="How many cards">
        {COUNTS.map((value) => (
          <Chip key={value ?? 'all'} type="radio" name="count" checked={count === value} onChange={() => setCount(value)}>
            {value ?? 'All'}
          </Chip>
        ))}
      </Choices>

      <Choices label="Which cards">
        {STATUSES.map((status) => (
          <Chip
            key={status}
            type="checkbox"
            name="status"
            checked={chosenStatuses.has(status)}
            onChange={() => setChosenStatuses(toggled(chosenStatuses, status))}
          >
            {STATUS_LABELS[status]}
          </Chip>
        ))}
      </Choices>

      <Choices label="Side shown">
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
      </Choices>

      {/* Stays in reach above the phone's tab bar, however long the list. */}
      <Button
        type="submit"
        disabled={drawn === 0}
        className="sticky bottom-[calc(4.5rem+env(safe-area-inset-bottom))] h-12 text-base shadow-lg disabled:bg-muted disabled:text-muted-foreground disabled:opacity-100 md:bottom-6"
      >
        {sessionDecks.length === 0
          ? 'Choose a deck'
          : drawn === 0
            ? 'No such card in these decks'
            : `Review ${drawn} ${drawn === 1 ? 'card' : 'cards'}`}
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
                    {deck.domainName} · {deckSummary(deck)}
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

/** E.g. "12 new, 3 not known, 1 mastered". */
function deckSummary(deck: ReviewDeck): string {
  return [
    ...STATUSES.map((status) => ({ cards: cardCount(deck, status), label: STATUS_LABELS[status] })),
    { cards: deck.counts.mastered, label: STATUS_LABELS.MASTERED },
  ]
    .filter(({ cards }) => cards > 0)
    .map(({ cards, label }) => `${cards} ${label.toLowerCase()}`)
    .join(', ')
}

function Choices({ label, children }: { label: string; children: ReactNode }) {
  return (
    <fieldset>
      <legend className="mb-3 text-lg font-semibold">{label}</legend>
      <div className="flex flex-wrap gap-2">{children}</div>
    </fieldset>
  )
}

function toggled<T>(set: ReadonlySet<T>, value: T): ReadonlySet<T> {
  const next = new Set(set)
  if (!next.delete(value)) next.add(value)
  return next
}
