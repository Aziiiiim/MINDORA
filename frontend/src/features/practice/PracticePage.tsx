import { useState } from 'react'
import { Navigate, useSearchParams } from 'react-router'
import { ApiError, errorMessage } from '@/api/client'
import { QueryError } from '@/components/QueryError'
import { CardBadge, Flashcard } from '@/features/review/Flashcard'
import { usePractise, usePracticeCards, type PracticeCard } from './api'
import { BackToReview } from './PracticeDecksPage'
import { cardKey, nextQueue, shuffled } from './queue'

export function PracticePage() {
  const [searchParams] = useSearchParams()
  const deckKeys = searchParams.getAll('deck')

  if (deckKeys.length === 0) return <Navigate to="/review/practice" replace />
  // Keyed by decks, so that other decks start a new loop.
  return <PracticeSession key={deckKeys.join()} deckKeys={deckKeys} />
}

function PracticeSession({ deckKeys }: { deckKeys: string[] }) {
  const cards = usePracticeCards(deckKeys)

  return (
    <>
      <BackToReview to="/review/practice" label="All decks" />
      {cards.isPending && (
        <p aria-busy="true" className="text-muted-foreground">
          Loading the cards…
        </p>
      )}
      {cards.isError &&
        (cards.error instanceof ApiError && cards.error.status === 404 ? (
          <p>One of these decks doesn’t exist, or is no longer in the content repository.</p>
        ) : (
          <QueryError error={cards.error} onRetry={() => cards.refetch()} />
        ))}
      {cards.isSuccess &&
        (cards.data.length === 0 ? (
          <p className="max-w-prose text-muted-foreground">
            There is nothing to practise yet. Finish a lesson of this deck’s module to open it.
          </p>
        ) : (
          <PracticeLoop cards={cards.data} showDeck={deckKeys.length > 1} />
        ))}
    </>
  )
}

/** Goes through the cards in random order, again and again, until the learner leaves. */
function PracticeLoop({ cards, showDeck }: { cards: PracticeCard[]; showDeck: boolean }) {
  const [queue, setQueue] = useState(() => shuffled(cards))
  // Tells two showings of the same card apart, so that each one starts hidden.
  const [showing, setShowing] = useState(0)
  const practise = usePractise()
  const card = queue[0]

  return (
    <div className="grid gap-3">
      <Flashcard
        key={`${cardKey(card)}-${showing}`}
        prompt={card.prompt}
        answer={card.answer}
        note={card.note}
        context={
          <>
            {showDeck && (
              <span>
                {card.domainName}, {card.deckTitle}
              </span>
            )}
            <CardBadge>Practice</CardBadge>
            {card.direction === 'REVERSE' && <CardBadge>Other way round</CardBadge>}
          </>
        }
        // The loop does not wait for the server: practice is history, the next card shows at once.
        pending={false}
        onRate={(rating, durationMs) => {
          practise.mutate({ cardId: card.cardId, direction: card.direction, rating, durationMs })
          setQueue(nextQueue(queue, rating === 'AGAIN', cards))
          setShowing((value) => value + 1)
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
