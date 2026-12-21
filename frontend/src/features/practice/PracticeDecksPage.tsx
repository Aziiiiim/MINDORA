import { ArrowLeft, ChevronRight } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { PageHeader } from '@/components/PageHeader'
import { QueryError } from '@/components/QueryError'
import { Button } from '@/components/ui/button'
import { spineColor } from '@/features/domains/domainColor'
import { cn } from '@/lib/utils'
import { deckKey, practicePath, usePracticeDecks, type PracticeDeck } from './api'

export function PracticeDecksPage() {
  const decks = usePracticeDecks()

  return (
    <>
      <BackToReview />
      <PageHeader
        title="Practice"
        description="Go over your decks as many times as you like. Practice never changes when cards are due for review."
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
          <DeckChoice decks={decks.data} />
        ))}
    </>
  )
}

/** One tap on a deck practises it; ticking several, of any domain, practises them together. */
function DeckChoice({ decks }: { decks: PracticeDeck[] }) {
  const [ticked, setTicked] = useState<ReadonlySet<string>>(new Set())
  const keys = decks.map(deckKey)
  const chosen = keys.filter((key) => ticked.has(key))

  const toggle = (key: string) => {
    const next = new Set(ticked)
    if (!next.delete(key)) next.add(key)
    setTicked(next)
  }

  return (
    <div className="grid gap-6">
      <ul aria-label="Decks" className="grid gap-3">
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
              {decks.length > 1 && (
                <label className="grid w-14 shrink-0 cursor-pointer place-items-center">
                  <input
                    type="checkbox"
                    checked={ticked.has(key)}
                    onChange={() => toggle(key)}
                    aria-label={`Combine ${deck.deckTitle}`}
                    className="size-5 cursor-pointer rounded-sm accent-primary outline-none focus-visible:ring-3 focus-visible:ring-ring/50"
                  />
                </label>
              )}
              <Link
                to={practicePath([key])}
                className={cn(
                  'group flex min-w-0 flex-1 items-center gap-4 rounded-r-lg py-4 pr-4 outline-none hover:bg-accent/40 focus-visible:ring-3 focus-visible:ring-ring/50 focus-visible:ring-inset',
                  decks.length === 1 && 'pl-5',
                )}
              >
                <span className="grid flex-1 gap-0.5">
                  <span className="font-semibold">{deck.deckTitle}</span>
                  <span className="text-sm text-muted-foreground">
                    {deck.domainName} · {deck.cardCount} {deck.cardCount === 1 ? 'card' : 'cards'}
                  </span>
                </span>
                <ChevronRight aria-hidden className="size-5 shrink-0 text-muted-foreground group-hover:text-foreground" />
              </Link>
            </li>
          )
        })}
      </ul>

      {decks.length > 1 && (
        // Stays in reach above the phone's tab bar, however long the list.
        <Button
          asChild
          className="sticky bottom-[calc(4.5rem+env(safe-area-inset-bottom))] h-12 text-base shadow-lg md:bottom-6"
        >
          <Link to={practicePath(chosen.length > 0 ? chosen : keys)}>
            {chosen.length === 0
              ? 'Practise all decks together'
              : `Practise ${chosen.length} ${chosen.length === 1 ? 'deck' : 'decks together'}`}
          </Link>
        </Button>
      )}
    </div>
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
