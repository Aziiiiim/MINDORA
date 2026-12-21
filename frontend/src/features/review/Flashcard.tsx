import { useEffect, useRef, useState, type ReactNode } from 'react'
import { Button } from '@/components/ui/button'
import type { Answer } from './api'

const ANSWERS: { value: Answer; label: string; key: string }[] = [
  { value: 'NOT_KNOWN', label: 'Not known', key: '1' },
  { value: 'HARD', label: 'Hard', key: '2' },
  { value: 'KNOWN', label: 'Knew it', key: '3' },
  { value: 'MASTERED', label: 'Mastered', key: '4' },
]

type FlashcardProps = {
  prompt: string
  answer: string
  note: string | null
  /** Where the card comes from and how it is shown, above the card. */
  context: ReactNode
  /** @param durationMs time from when the card appeared to the answer */
  onAnswer: (answer: Answer, durationMs: number) => void
}

/**
 * A card to recall: the prompt, then the answer once turned over, then how well it was known. Mount it with a key
 * per card, so that each card starts hidden and with its own timer. Space or Enter turns it over;
 * keys 1 to 4 answer.
 */
export function Flashcard({ prompt, answer, note, context, onAnswer }: FlashcardProps) {
  const [revealed, setRevealed] = useState(false)
  const shownAt = useRef(0)

  useEffect(() => {
    shownAt.current = performance.now()
  }, [])

  const choose = (value: Answer) => onAnswer(value, Math.round(performance.now() - shownAt.current))

  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.altKey || event.ctrlKey || event.metaKey || event.repeat) return
      if (!revealed && (event.key === ' ' || event.key === 'Enter')) {
        event.preventDefault()
        setRevealed(true)
        return
      }
      const choice = ANSWERS.find(({ key }) => key === event.key)
      if (revealed && choice) choose(choice.value)
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  })

  return (
    <section aria-label="Card" className="grid gap-6">
      <p className="flex flex-wrap items-center gap-x-3 gap-y-1 text-sm text-muted-foreground">{context}</p>

      <div className="grid min-h-64 content-center gap-6 rounded-2xl border bg-card px-6 py-10 text-center">
        <p className="font-heading text-3xl font-semibold text-balance md:text-4xl">{prompt}</p>
        {revealed && (
          <div className="grid gap-3 border-t pt-6">
            <p className="text-2xl text-balance">{answer}</p>
            {note && <p className="text-muted-foreground">{note}</p>}
          </div>
        )}
      </div>

      {revealed ? (
        <div role="group" aria-label="How well did you know it?" className="grid grid-cols-4 gap-2">
          {ANSWERS.map(({ value, label, key }) => (
            <Button
              key={value}
              variant={value === 'KNOWN' ? 'default' : 'outline'}
              className="h-16 px-1 text-sm sm:text-base"
              onClick={() => choose(value)}
              aria-keyshortcuts={key}
            >
              {label}
            </Button>
          ))}
        </div>
      ) : (
        <Button className="h-16 text-base" onClick={() => setRevealed(true)} aria-keyshortcuts="Space Enter">
          Show answer
        </Button>
      )}

      <p className="hidden text-center text-sm text-muted-foreground md:block">
        {revealed ? 'Keys 1 to 4 answer.' : 'Space shows the answer.'}
      </p>
    </section>
  )
}

/** The small labels next to a card's origin. */
export function CardBadge({ children }: { children: ReactNode }) {
  return <span className="rounded-full bg-muted px-2 py-0.5 font-semibold text-foreground">{children}</span>
}
