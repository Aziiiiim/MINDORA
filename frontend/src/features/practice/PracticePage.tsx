import { useState } from 'react'
import { useParams } from 'react-router'
import { ApiError, errorMessage } from '@/api/client'
import { QueryError } from '@/components/QueryError'
import { CardBadge, Flashcard } from '@/features/review/Flashcard'
import { usePractise, usePracticeCards, type PracticeCard } from './api'
import { BackToReview } from './PracticeDecksPage'
import { cardKey, nextQueue, shuffled } from './queue'

export function PracticePage() {
  const { slug = '', deckId = '' } = useParams()
  const cards = usePracticeCards(slug, deckId)

  return (
    <>
      <BackToReview to="/review/practice" label="All decks" />
      {cards.isPending && (
        <p aria-busy="true" className="text-muted-foreground">
          Loading the deck…
        </p>
      )}
      {cards.isError &&
        (cards.error instanceof ApiError && cards.error.status === 404 ? (
          <p>This deck doesn’t exist, or is no longer in the content repository.</p>
        ) : (
          <QueryError error={cards.error} onRetry={() => cards.refetch()} />
        ))}
      {cards.isSuccess &&
        (cards.data.length === 0 ? (
          <p className="max-w-prose text-muted-foreground">
            None of this deck’s cards has been met in review yet, so there is nothing to practise.
          </p>
        ) : (
          <PracticeLoop cards={cards.data} />
        ))}
    </>
  )
}

/** Goes through the deck in random order, round after round, until the learner leaves. */
function PracticeLoop({ cards }: { cards: PracticeCard[] }) {
  const [queue, setQueue] = useState(() => shuffled(cards))
  const [round, setRound] = useState(1)
  const [answered, setAnswered] = useState(0)
  const practise = usePractise()
  const card = queue[0]

  return (
    <div className="grid gap-3">
      <p className="flex justify-between text-sm text-muted-foreground tabular-nums">
        <span>Round {round}</span>
        <span>
          {answered} answered · {queue.length} left in this round
        </span>
      </p>
      <Flashcard
        key={`${cardKey(card)}-${answered}`}
        prompt={card.prompt}
        answer={card.answer}
        note={card.note}
        context={
          <>
            <CardBadge>Practice</CardBadge>
            {card.direction === 'REVERSE' && <CardBadge>Other way round</CardBadge>}
          </>
        }
        // The loop does not wait for the server: practice is history, the next card shows at once.
        pending={false}
        onRate={(rating, durationMs) => {
          practise.mutate({ cardId: card.cardId, direction: card.direction, rating, durationMs })
          const next = nextQueue(queue, rating === 'AGAIN', cards)
          setQueue(next.queue)
          if (next.newRound) setRound((value) => value + 1)
          setAnswered((value) => value + 1)
        }}
      />
      {practise.isError && (
        <p role="alert" className="text-sm text-destructive">
          The last answer could not be saved: {errorMessage(practise.error)}
        </p>
      )}
    </div>
  )
}
