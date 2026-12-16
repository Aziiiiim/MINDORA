import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router'
import { ApiError, errorMessage } from '@/api/client'
import { PageHeader } from '@/components/PageHeader'
import { QueryError } from '@/components/QueryError'
import { Button } from '@/components/ui/button'
import { useAnswer, useReviewSession, type Rating, type ReviewCard, type ReviewSession } from './api'
import { formatInterval, formatNextDue } from './format'

export function ReviewPage() {
  const session = useReviewSession()

  return (
    <>
      <PageHeader title="Review" action={session.isSuccess && <SessionCounts session={session.data} />} />

      {session.isPending && (
        <p aria-busy="true" className="text-muted-foreground">
          Loading your cards…
        </p>
      )}
      {session.isError && <QueryError error={session.error} onRetry={() => session.refetch()} />}
      {session.isSuccess &&
        (session.data.card ? (
          // Keyed by card, so that each card starts hidden and with its own timer.
          <CardReview key={`${session.data.card.cardId}-${session.data.card.direction}`} card={session.data.card} />
        ) : (
          <SessionOver session={session.data} />
        ))}
    </>
  )
}

function SessionCounts({ session }: { session: ReviewSession }) {
  return (
    <p className="flex gap-4 text-sm text-muted-foreground">
      <span>
        <strong className="text-base font-semibold text-foreground tabular-nums">{session.dueCount}</strong> to review
      </span>
      <span>
        <strong className="text-base font-semibold text-primary tabular-nums">{session.newCount}</strong> new
      </span>
    </p>
  )
}

const RATINGS: { rating: Rating; label: string; key: string }[] = [
  { rating: 'AGAIN', label: 'Again', key: '1' },
  { rating: 'HARD', label: 'Hard', key: '2' },
  { rating: 'GOOD', label: 'Good', key: '3' },
  { rating: 'EASY', label: 'Easy', key: '4' },
]

function CardReview({ card }: { card: ReviewCard }) {
  const [revealed, setRevealed] = useState(false)
  const shownAt = useRef(0)
  const answer = useAnswer()

  // The answer time counts from when the card appears (the component is remounted for each card).
  useEffect(() => {
    shownAt.current = performance.now()
  }, [])

  const rate = (rating: Rating) => {
    if (answer.isPending) return
    answer.mutate({
      cardId: card.cardId,
      direction: card.direction,
      rating,
      durationMs: Math.round(performance.now() - shownAt.current),
    })
  }

  // Space or Enter turns the card over; 1 to 4 answer, once it is turned over.
  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.altKey || event.ctrlKey || event.metaKey || event.repeat) return
      if (!revealed && (event.key === ' ' || event.key === 'Enter')) {
        event.preventDefault()
        setRevealed(true)
        return
      }
      const choice = RATINGS.find(({ key }) => key === event.key)
      if (revealed && choice) rate(choice.rating)
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  })

  return (
    <section aria-label="Card" className="grid gap-6">
      <p className="flex flex-wrap items-center gap-x-3 gap-y-1 text-sm text-muted-foreground">
        <span>
          {card.domainName}, {card.deckTitle}
        </span>
        {card.isNew && <span className="rounded-full bg-primary/10 px-2 py-0.5 font-semibold text-primary">New</span>}
        {card.direction === 'REVERSE' && (
          <span className="rounded-full bg-muted px-2 py-0.5 font-semibold text-foreground">Other way round</span>
        )}
      </p>

      <div className="grid min-h-64 content-center gap-6 rounded-2xl border bg-card px-6 py-10 text-center">
        <p className="font-heading text-3xl font-semibold text-balance md:text-4xl">{card.prompt}</p>
        {revealed && (
          <div className="grid gap-3 border-t pt-6">
            <p className="text-2xl text-balance">{card.answer}</p>
            {card.note && <p className="text-muted-foreground">{card.note}</p>}
          </div>
        )}
      </div>

      {revealed ? (
        <div role="group" aria-label="How well did you remember?" className="grid grid-cols-4 gap-2">
          {RATINGS.map(({ rating, label, key }) => (
            <Button
              key={rating}
              variant={rating === 'GOOD' ? 'default' : 'outline'}
              className="h-16 flex-col gap-0.5 text-base"
              onClick={() => rate(rating)}
              disabled={answer.isPending}
              aria-keyshortcuts={key}
            >
              {label}
              <span className="text-xs font-normal opacity-80">
                {formatInterval(card.intervals[rating.toLowerCase() as Lowercase<Rating>])}
              </span>
            </Button>
          ))}
        </div>
      ) : (
        <Button className="h-16 text-base" onClick={() => setRevealed(true)} aria-keyshortcuts="Space Enter">
          Show answer
        </Button>
      )}

      {answer.isError && (
        <p role="alert" className="text-sm text-destructive">
          {answer.error instanceof ApiError && answer.error.status === 409
            ? 'This card was already answered, maybe in another tab. Here is the next one.'
            : errorMessage(answer.error)}
        </p>
      )}

      <p className="hidden text-center text-sm text-muted-foreground md:block">
        {revealed ? 'Keys 1 to 4 answer.' : 'Space shows the answer.'}
      </p>
    </section>
  )
}

function SessionOver({ session }: { session: ReviewSession }) {
  if (!session.nextDueAt) {
    return (
      <p className="max-w-prose text-muted-foreground">
        No cards to review yet. Cards come from the decks of your{' '}
        <Link to="/domains" className="font-semibold text-primary underline underline-offset-4">
          domains
        </Link>
        .
      </p>
    )
  }
  return (
    <div className="grid gap-2">
      <p className="font-heading text-2xl font-semibold">You’re done for now.</p>
      <p className="text-muted-foreground">The next card is due {formatNextDue(session.nextDueAt)}.</p>
    </div>
  )
}
