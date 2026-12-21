import { ArrowLeft, ArrowRight } from 'lucide-react'
import { useState } from 'react'
import { Link, useParams } from 'react-router'
import { ApiError, errorMessage } from '@/api/client'
import { QueryError } from '@/components/QueryError'
import { Button } from '@/components/ui/button'
import { useDeck, useSetMastered, type CardStatus, type Deck, type DeckCard } from './api'
import { Chip } from './Chip'
import { STATUS_LABELS, STATUSES } from './settings'

const ALL_STATUSES: readonly CardStatus[] = [...STATUSES, 'MASTERED']

/** A deck's cards with their status, and the way to set a card aside or bring it back. */
export function DeckPage() {
  const { slug = '', deckId = '' } = useParams()
  const deck = useDeck(slug, deckId)

  return (
    <>
      <Link
        to={`/domains/${slug}`}
        className="mb-6 inline-flex items-center gap-1.5 rounded-sm text-sm text-muted-foreground outline-none hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/50"
      >
        <ArrowLeft aria-hidden className="size-4" /> {deck.data?.domainName ?? 'Domain'}
      </Link>
      {deck.isPending && (
        <p aria-busy="true" className="text-muted-foreground">
          Loading the deck…
        </p>
      )}
      {deck.isError &&
        (deck.error instanceof ApiError && deck.error.status === 404 ? (
          <p>This deck doesn’t exist, or is no longer in the content repository.</p>
        ) : (
          <QueryError error={deck.error} onRetry={() => deck.refetch()} />
        ))}
      {deck.isSuccess && <DeckCards deck={deck.data} slug={slug} deckId={deckId} />}
    </>
  )
}

function DeckCards({ deck, slug, deckId }: { deck: Deck; slug: string; deckId: string }) {
  const [filter, setFilter] = useState<CardStatus | null>(null)
  const count = (status: CardStatus) => deck.cards.filter((card) => card.status === status).length
  const present = ALL_STATUSES.filter((status) => count(status) > 0)
  // Bringing back the last mastered card empties that filter: every card shows again.
  const shownStatus = filter !== null && present.includes(filter) ? filter : null
  const shown = shownStatus === null ? deck.cards : deck.cards.filter((card) => card.status === shownStatus)

  return (
    <div className="grid gap-6">
      <h1 className="text-3xl font-bold md:text-4xl">{deck.deckTitle}</h1>
      {deck.cards.length === 0 ? (
        <p className="text-muted-foreground">This deck has no cards.</p>
      ) : (
        <>
          <Button asChild className="h-12 justify-self-start px-6 text-base">
            <Link to={`/review?${new URLSearchParams({ deck: `${slug}/${deckId}` })}`}>
              Review this deck <ArrowRight aria-hidden />
            </Link>
          </Button>

          <fieldset>
            <legend className="sr-only">Cards shown</legend>
            <div className="flex flex-wrap gap-2">
              <Chip type="radio" name="filter" checked={shownStatus === null} onChange={() => setFilter(null)}>
                All {deck.cards.length}
              </Chip>
              {present.map((status) => (
                <Chip
                  key={status}
                  type="radio"
                  name="filter"
                  checked={shownStatus === status}
                  onChange={() => setFilter(status)}
                >
                  {STATUS_LABELS[status]} {count(status)}
                </Chip>
              ))}
            </div>
          </fieldset>

          <ul aria-label="Cards" className="grid divide-y rounded-lg border bg-card px-4">
            {shown.map((card) => (
              <CardRow key={card.cardId} card={card} slug={slug} deckId={deckId} />
            ))}
          </ul>
        </>
      )}
    </div>
  )
}

function CardRow({ card, slug, deckId }: { card: DeckCard; slug: string; deckId: string }) {
  const setMastered = useSetMastered(slug, deckId)
  const mastered = card.status === 'MASTERED'

  return (
    <li className="grid gap-1 py-3">
      <div className="flex items-center gap-3">
        <div className="grid min-w-0 flex-1 gap-0.5">
          <span className="font-semibold">{card.front}</span>
          <span>{card.back}</span>
          {card.note && <span className="text-sm text-muted-foreground">{card.note}</span>}
          <span className="text-sm text-muted-foreground">{STATUS_LABELS[card.status]}</span>
        </div>
        <Button
          variant={mastered ? 'outline' : 'ghost'}
          className="h-11 px-3"
          aria-label={mastered ? `Bring back ${card.front}` : `Set aside ${card.front}`}
          onClick={() => setMastered.mutate({ cardId: card.cardId, mastered: !mastered })}
          disabled={setMastered.isPending}
        >
          {mastered ? 'Bring back' : 'Set aside'}
        </Button>
      </div>
      {setMastered.isError && (
        <p role="alert" className="text-sm text-destructive">
          {errorMessage(setMastered.error)}
        </p>
      )}
    </li>
  )
}
