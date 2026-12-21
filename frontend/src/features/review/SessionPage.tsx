import { ArrowLeft } from 'lucide-react'
import { useState } from 'react'
import { Link, Navigate, useSearchParams } from 'react-router'
import { ApiError, errorMessage } from '@/api/client'
import { QueryError } from '@/components/QueryError'
import { Button } from '@/components/ui/button'
import { useAnswer, useSessionCards, type SessionCard } from './api'
import { CardBadge, Flashcard } from './Flashcard'
import { answerCard, endLoop, skipRound, startLoop, troubleCards, type Loop } from './loop'
import { parseSettings, type SessionSettings } from './settings'

export function SessionPage() {
  const [searchParams] = useSearchParams()
  const settings = parseSettings(searchParams)

  if (settings.decks.length === 0) return <Navigate to="/review" replace />
  return <Session key={searchParams.toString()} settings={settings} />
}

function Session({ settings }: { settings: SessionSettings }) {
  const cards = useSessionCards(settings)

  return (
    <>
      <Link
        to="/review"
        className="mb-6 inline-flex items-center gap-1.5 rounded-sm text-sm text-muted-foreground outline-none hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/50"
      >
        <ArrowLeft aria-hidden className="size-4" /> Review
      </Link>
      {cards.isPending && (
        <p aria-busy="true" className="text-muted-foreground">
          Drawing your cards…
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
          <p className="max-w-prose text-muted-foreground">No card matches these choices any more.</p>
        ) : (
          // Keyed by draw, so that new cards start a new session.
          <SessionLoop
            key={cards.dataUpdatedAt}
            cards={cards.data}
            onDrawAgain={() => cards.refetch()}
            drawing={cards.isFetching}
          />
        ))}
    </>
  )
}

type SessionLoopProps = { cards: SessionCard[]; onDrawAgain: () => void; drawing: boolean }

function SessionLoop({ cards, onDrawAgain, drawing }: SessionLoopProps) {
  const [loop, setLoop] = useState(() => startLoop(cards))
  // Tells two showings of the same card apart, so that each one starts hidden.
  const [showing, setShowing] = useState(0)
  const answer = useAnswer()
  const current = loop.queue[0]?.card

  const goTo = (next: Loop) => {
    setLoop(next)
    setShowing((value) => value + 1)
  }

  return (
    <div className="grid gap-3">
      {current ? (
        <>
          <Flashcard
            key={showing}
            prompt={current.prompt}
            answer={current.answer}
            note={current.note}
            context={
              <>
                <span>
                  {current.domainName}, {current.deckTitle}
                </span>
                {loop.rounds.length > 1 && <CardBadge>{roundLabel(loop)}</CardBadge>}
                {current.direction === 'REVERSE' && <CardBadge>Other way round</CardBadge>}
              </>
            }
            onAnswer={(value, durationMs) => {
              answer.mutate({ cardId: current.cardId, direction: current.direction, answer: value, durationMs })
              goTo(answerCard(loop, value))
            }}
          />
          <div className="mt-3 flex justify-center gap-2">
            {loop.round < loop.rounds.length - 1 && (
              <Button variant="ghost" className="h-11 px-4 text-muted-foreground" onClick={() => goTo(skipRound(loop))}>
                Move on to the next group
              </Button>
            )}
            <Button variant="ghost" className="h-11 px-4 text-muted-foreground" onClick={() => goTo(endLoop(loop))}>
              Finish
            </Button>
          </div>
        </>
      ) : (
        <SessionOver
          trouble={troubleCards(loop)}
          // Started as cards not known, whatever the last answer was: the point is to insist on them.
          onRetry={(trouble) => goTo(startLoop(trouble.map((card) => ({ ...card, status: 'NOT_KNOWN' }))))}
          onDrawAgain={onDrawAgain}
          drawing={drawing}
        />
      )}
      {answer.isError && (
        <p role="alert" className="text-sm text-destructive">
          The last answer could not be saved: {errorMessage(answer.error)}
        </p>
      )}
    </div>
  )
}

function roundLabel(loop: Loop): string {
  const groups = loop.rounds[loop.round]
  return groups.length === 1 ? `Group ${groups[0] + 1}` : `Groups 1 to ${groups.length} mixed`
}

type SessionOverProps = {
  trouble: SessionCard[]
  onRetry: (trouble: SessionCard[]) => void
  onDrawAgain: () => void
  drawing: boolean
}

function SessionOver({ trouble, onRetry, onDrawAgain, drawing }: SessionOverProps) {
  return (
    <section aria-labelledby="session-over" className="grid gap-6">
      <div className="grid gap-2">
        <h1 id="session-over" className="text-2xl font-semibold">
          Session over
        </h1>
        <p className="text-muted-foreground">
          {trouble.length === 0 ? 'No card gave you trouble.' : 'These cards gave you trouble:'}
        </p>
      </div>
      {trouble.length > 0 && (
        <ul className="grid divide-y rounded-lg border bg-card px-4">
          {trouble.map((card) => (
            <li key={card.cardId} className="grid gap-0.5 py-3">
              <span className="font-semibold">{card.prompt}</span>
              <span className="text-muted-foreground">{card.answer}</span>
            </li>
          ))}
        </ul>
      )}
      <div className="grid gap-2 sm:flex">
        {trouble.length > 0 && (
          <Button className="h-12 px-6 text-base" onClick={() => onRetry(trouble)}>
            Go over {trouble.length === 1 ? 'this card' : `these ${trouble.length} cards`} again
          </Button>
        )}
        <Button
          variant={trouble.length > 0 ? 'outline' : 'default'}
          className="h-12 px-6 text-base"
          onClick={onDrawAgain}
          disabled={drawing}
        >
          Draw new cards
        </Button>
      </div>
    </section>
  )
}
