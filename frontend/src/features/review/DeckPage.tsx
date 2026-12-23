import { ArrowLeft, ArrowRight } from 'lucide-react'
import { Link, useParams } from 'react-router'
import { QueryError } from '@/components/QueryError'
import { Button } from '@/components/ui/button'
import { deckKey, useReviewDecks, type ReviewDeck } from './api'
import { textDirection } from '@/lib/arabic'

/** A deck's cards, in deck order. */
export function DeckPage() {
  const { slug = '', deckId = '' } = useParams()
  const decks = useReviewDecks()
  const deck = decks.data?.find((candidate) => candidate.domainSlug === slug && candidate.deckId === deckId)

  return (
    <>
      <Link
        to={`/domains/${slug}`}
        className="mb-6 inline-flex items-center gap-1.5 rounded-sm text-sm text-muted-foreground outline-none hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/50"
      >
        <ArrowLeft aria-hidden className="size-4" /> {deck?.domainName ?? 'Domain'}
      </Link>
      {decks.isPending && (
        <p aria-busy="true" className="text-muted-foreground">
          Loading the deck…
        </p>
      )}
      {decks.isError && <QueryError error={decks.error} onRetry={() => decks.refetch()} />}
      {decks.isSuccess &&
        (deck ? (
          <DeckCards deck={deck} />
        ) : (
          // Decks without cards are not listed either.
          <p>This deck has no cards, or is no longer in the content repository.</p>
        ))}
    </>
  )
}

function DeckCards({ deck }: { deck: ReviewDeck }) {
  return (
    <div className="grid gap-6">
      <h1 className="text-3xl font-bold md:text-4xl">{deck.deckTitle}</h1>
      <Button asChild className="h-12 justify-self-start px-6 text-base">
        <Link to={`/review?${new URLSearchParams({ deck: deckKey(deck) })}`}>
          Review this deck <ArrowRight aria-hidden />
        </Link>
      </Button>
      <ul aria-label="Cards" className="grid divide-y rounded-lg border bg-card px-4">
        {deck.cards.map((card) => (
          <li key={card.cardId} className="grid gap-0.5 py-3">
            <span {...textDirection(card.front)} className="font-semibold">
              {card.front}
            </span>
            <span {...textDirection(card.back)}>{card.back}</span>
            {card.note && (
              <span {...textDirection(card.note)} className="text-sm text-muted-foreground">
                {card.note}
              </span>
            )}
          </li>
        ))}
      </ul>
    </div>
  )
}
