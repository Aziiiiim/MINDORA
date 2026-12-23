import { ArrowLeft } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, Navigate, useLocation } from 'react-router'
import { Button } from '@/components/ui/button'
import { shuffled, type SessionCard } from './session'
import { textDirection } from '@/lib/arabic'

/** What the review page hands over to the session, in the history entry: it survives a reload. */
export type SessionState = { cards: SessionCard[] }

export function SessionPage() {
  const state = useLocation().state as SessionState | null

  // Opened without cards, e.g. from a bookmark: there is nothing to go through.
  if (!state?.cards?.length) return <Navigate to="/review" replace />
  return <Session cards={state.cards} />
}

function Session({ cards: initialCards }: { cards: SessionCard[] }) {
  const [cards, setCards] = useState(initialCards)
  const [index, setIndex] = useState(0)
  const [revealed, setRevealed] = useState(false)
  const current = cards[index]

  const next = () => {
    setIndex(index + 1)
    setRevealed(false)
  }
  const restart = () => {
    setCards(shuffled(cards))
    setIndex(0)
    setRevealed(false)
  }

  useEffect(() => {
    if (!current) return
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.altKey || event.ctrlKey || event.metaKey || event.repeat) return
      // A focused button already reacts to Space and Enter on its own.
      if (event.target instanceof HTMLButtonElement) return
      if (event.key === ' ' || event.key === 'Enter' || event.key === 'ArrowRight') {
        event.preventDefault()
        if (!revealed && event.key !== 'ArrowRight') setRevealed(true)
        else next()
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  })

  return (
    <>
      <div className="mb-6 flex items-center justify-between gap-4">
        <Link
          to="/review"
          className="inline-flex items-center gap-1.5 rounded-sm text-sm text-muted-foreground outline-none hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/50"
        >
          <ArrowLeft aria-hidden className="size-4" /> Review
        </Link>
        {current && (
          <span className="text-sm text-muted-foreground tabular-nums">
            {index + 1} / {cards.length}
          </span>
        )}
      </div>

      {current ? (
        <section aria-label="Card" className="grid gap-6">
          <p className="flex flex-wrap items-center gap-x-3 gap-y-1 text-sm text-muted-foreground">
            <span>
              {current.domainName}, {current.deckTitle}
            </span>
            {current.reversed && (
              <span className="rounded-full bg-muted px-2 py-0.5 font-semibold text-foreground">Other way round</span>
            )}
          </p>

          <button
            type="button"
            onClick={() => setRevealed(true)}
            disabled={revealed}
            aria-label={revealed ? undefined : `Show the answer: ${current.prompt}`}
            className="grid min-h-64 cursor-pointer content-center gap-6 rounded-2xl border bg-card px-6 py-10 text-center outline-none hover:bg-accent/20 focus-visible:ring-3 focus-visible:ring-ring/50 disabled:cursor-default disabled:hover:bg-card"
          >
            <span {...textDirection(current.prompt)} className="font-heading text-3xl font-semibold text-balance md:text-4xl">
              {current.prompt}
            </span>
            {revealed ? (
              <span className="grid gap-3 border-t pt-6">
                <span {...textDirection(current.answer)} className="text-2xl text-balance">
                  {current.answer}
                </span>
                {current.note && (
                  <span {...textDirection(current.note)} className="text-muted-foreground">
                    {current.note}
                  </span>
                )}
              </span>
            ) : (
              <span className="text-sm text-muted-foreground">Tap to show the answer</span>
            )}
          </button>

          <Button className="h-16 text-base" onClick={next} aria-keyshortcuts="ArrowRight">
            Next
          </Button>

          <p className="hidden text-center text-sm text-muted-foreground md:block">
            Space shows the answer, then goes to the next card.
          </p>
        </section>
      ) : (
        <section aria-labelledby="session-over" className="grid gap-6">
          <div className="grid gap-2">
            <h1 id="session-over" className="text-2xl font-semibold">
              Session over
            </h1>
            <p className="text-muted-foreground">
              You went through {cards.length} {cards.length === 1 ? 'card' : 'cards'}.
            </p>
          </div>
          <div className="grid gap-2 sm:flex">
            <Button className="h-12 px-6 text-base" onClick={restart}>
              Go through them again
            </Button>
            <Button asChild variant="outline" className="h-12 px-6 text-base">
              <Link to="/review">Choose other cards</Link>
            </Button>
          </div>
        </section>
      )}
    </>
  )
}
