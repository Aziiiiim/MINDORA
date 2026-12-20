import { Link } from 'react-router'
import { ApiError, errorMessage } from '@/api/client'
import { PageHeader } from '@/components/PageHeader'
import { QueryError } from '@/components/QueryError'
import { useAnswer, useReviewSession, type Rating, type ReviewCard, type ReviewSession } from './api'
import { CardBadge, Flashcard } from './Flashcard'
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

      <Link
        to="/review/practice"
        className="mt-10 inline-flex items-center gap-1 rounded-sm text-sm font-semibold text-primary underline-offset-4 outline-none hover:underline focus-visible:ring-3 focus-visible:ring-ring/50"
      >
        Practise a deck freely, as long as you like
      </Link>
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

function CardReview({ card }: { card: ReviewCard }) {
  const answer = useAnswer()

  return (
    <div className="grid gap-3">
      <Flashcard
        prompt={card.prompt}
        answer={card.answer}
        note={card.note}
        context={
          <>
            <span>
              {card.domainName}, {card.deckTitle}
            </span>
            {card.isNew && <CardBadge tone="primary">New</CardBadge>}
            {card.direction === 'REVERSE' && <CardBadge>Other way round</CardBadge>}
          </>
        }
        hint={(rating) => formatInterval(card.intervals[rating.toLowerCase() as Lowercase<Rating>])}
        pending={answer.isPending}
        onRate={(rating, durationMs) =>
          answer.mutate({ cardId: card.cardId, direction: card.direction, rating, durationMs })
        }
      />
      {answer.isError && (
        <p role="alert" className="text-sm text-destructive">
          {answer.error instanceof ApiError && answer.error.status === 409
            ? 'This card was already answered, maybe in another tab. Here is the next one.'
            : errorMessage(answer.error)}
        </p>
      )}
    </div>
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
