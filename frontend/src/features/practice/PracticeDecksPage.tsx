import { ArrowLeft, ChevronRight } from 'lucide-react'
import { Link } from 'react-router'
import { PageHeader } from '@/components/PageHeader'
import { QueryError } from '@/components/QueryError'
import { spineColor } from '@/features/domains/domainColor'
import { usePracticeDecks } from './api'

export function PracticeDecksPage() {
  const decks = usePracticeDecks()

  return (
    <>
      <BackToReview />
      <PageHeader
        title="Practice"
        description="Go over a deck as many times as you like. Practice never changes when cards are due for review."
      />
      {decks.isPending && (
        <p aria-busy="true" className="text-muted-foreground">
          Loading your decks…
        </p>
      )}
      {decks.isError && <QueryError error={decks.error} onRetry={() => decks.refetch()} />}
      {decks.isSuccess &&
        (decks.data.length === 0 ? (
          <p className="max-w-prose text-muted-foreground">
            Nothing to practise yet. A deck opens here as soon as you finish a lesson of its module.
          </p>
        ) : (
          <ul aria-label="Decks" className="grid gap-3">
            {decks.data.map((deck) => (
              <li key={`${deck.domainSlug}/${deck.deckId}`}>
                <Link
                  to={`/review/practice/${deck.domainSlug}/${deck.deckId}`}
                  className="group relative flex items-center gap-4 overflow-hidden rounded-r-lg border border-l-0 bg-card py-4 pr-4 pl-7 outline-none hover:bg-accent/40 focus-visible:ring-3 focus-visible:ring-ring/50"
                >
                  <span
                    aria-hidden
                    className="absolute inset-y-0 left-0 w-2"
                    style={{ backgroundColor: spineColor(deck.domainSlug) }}
                  />
                  <span className="grid flex-1 gap-0.5">
                    <span className="font-semibold">{deck.deckTitle}</span>
                    <span className="text-sm text-muted-foreground">
                      {deck.domainName} · {deck.cardCount} {deck.cardCount === 1 ? 'card' : 'cards'}
                    </span>
                  </span>
                  <ChevronRight aria-hidden className="size-5 shrink-0 text-muted-foreground group-hover:text-foreground" />
                </Link>
              </li>
            ))}
          </ul>
        ))}
    </>
  )
}

export function BackToReview({ to = '/review', label = 'Review' }: { to?: string; label?: string }) {
  return (
    <Link
      to={to}
      className="mb-6 inline-flex items-center gap-1.5 rounded-sm text-sm text-muted-foreground outline-none hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/50"
    >
      <ArrowLeft aria-hidden className="size-4" /> {label}
    </Link>
  )
}
