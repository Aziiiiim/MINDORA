import { Check } from 'lucide-react'
import { useId, useRef, useState, type FormEvent } from 'react'
import { errorMessage } from '@/api/client'
import { PageHeader } from '@/components/PageHeader'
import { QueryError } from '@/components/QueryError'
import { Button } from '@/components/ui/button'
import { useDomains, type LearningDomain } from '@/features/domains/api'
import { useCapture, useEditCapture, useRecentCaptures, useRemoveCapture, type CapturedCard } from './api'
import { readLastDomain, rememberLastDomain } from './lastDomain'

const fieldClass =
  'w-full rounded-lg border bg-card px-3 text-base outline-none placeholder:text-muted-foreground focus-visible:ring-3 focus-visible:ring-ring/50'

export function CapturePage() {
  const domains = useDomains()

  return (
    <>
      <PageHeader
        title="Capture"
        description="A new word or fact, as it comes up. It is reviewable at once, in its domain’s inbox."
      />
      {domains.isPending && (
        <p aria-busy="true" className="text-muted-foreground">
          Loading…
        </p>
      )}
      {domains.isError && <QueryError error={domains.error} onRetry={() => domains.refetch()} />}
      {domains.isSuccess &&
        (domains.data.length === 0 ? (
          <p className="max-w-prose text-muted-foreground">
            No domains yet. Cards are captured into a domain: add one to the content repository first.
          </p>
        ) : (
          <>
            <CaptureForm domains={domains.data} />
            <RecentCaptures />
          </>
        ))}
    </>
  )
}

function CaptureForm({ domains }: { domains: LearningDomain[] }) {
  const last = readLastDomain()
  const [domain, setDomain] = useState(
    domains.some((option) => option.slug === last) ? (last as string) : domains[0].slug,
  )
  const [front, setFront] = useState('')
  const [back, setBack] = useState('')
  const [note, setNote] = useState('')
  const [saved, setSaved] = useState<string | null>(null)
  const frontRef = useRef<HTMLInputElement>(null)
  const capture = useCapture()
  const ids = { domain: useId(), front: useId(), back: useId(), note: useId() }
  const ready = front.trim() !== '' && back.trim() !== ''

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (!ready || capture.isPending) return
    try {
      await capture.mutateAsync({ domainSlug: domain, front, back, note: note.trim() === '' ? null : note })
      rememberLastDomain(domain)
      setSaved(front.trim())
      setFront('')
      setBack('')
      setNote('')
      // Ready for the next card straight away.
      frontRef.current?.focus()
    } catch {
      // The error is shown below and the fields keep their text.
    }
  }

  return (
    <form onSubmit={submit} className="mb-12 grid gap-4">
      <div className="grid gap-1">
        <label htmlFor={ids.domain} className="text-sm text-muted-foreground">
          Domain
        </label>
        <select
          id={ids.domain}
          value={domain}
          onChange={(event) => setDomain(event.target.value)}
          className={`${fieldClass} h-11`}
        >
          {domains.map((option) => (
            <option key={option.slug} value={option.slug}>
              {option.name}
            </option>
          ))}
        </select>
      </div>
      <div className="grid gap-1">
        <label htmlFor={ids.front} className="text-sm text-muted-foreground">
          Front
        </label>
        <input
          id={ids.front}
          ref={frontRef}
          value={front}
          onChange={(event) => {
            setFront(event.target.value)
            setSaved(null)
          }}
          maxLength={500}
          autoComplete="off"
          autoCapitalize="sentences"
          placeholder="e.g. Sudah makan?"
          className={`${fieldClass} h-12`}
        />
      </div>
      <div className="grid gap-1">
        <label htmlFor={ids.back} className="text-sm text-muted-foreground">
          Back
        </label>
        <input
          id={ids.back}
          value={back}
          onChange={(event) => setBack(event.target.value)}
          maxLength={500}
          autoComplete="off"
          placeholder="e.g. Tu as mangé ? (a common greeting)"
          className={`${fieldClass} h-12`}
        />
      </div>
      <div className="grid gap-1">
        <label htmlFor={ids.note} className="text-sm text-muted-foreground">
          Note <span className="font-normal">(optional, shown with the answer)</span>
        </label>
        <input
          id={ids.note}
          value={note}
          onChange={(event) => setNote(event.target.value)}
          maxLength={1000}
          autoComplete="off"
          className={`${fieldClass} h-11`}
        />
      </div>
      <div className="flex flex-wrap items-center gap-4">
        <Button type="submit" className="h-12 px-6 text-base" disabled={!ready || capture.isPending}>
          Add card
        </Button>
        {saved && (
          <p role="status" className="inline-flex items-center gap-2 font-semibold text-primary">
            <Check aria-hidden className="size-5" /> “{saved}” added
          </p>
        )}
      </div>
      {capture.isError && (
        <p role="alert" className="text-sm text-destructive">
          {errorMessage(capture.error)}
        </p>
      )}
    </form>
  )
}

function RecentCaptures() {
  const captures = useRecentCaptures()
  if (!captures.isSuccess || captures.data.length === 0) return null

  return (
    <section aria-labelledby="recent" className="grid gap-3">
      <h2 id="recent" className="text-xl font-semibold">
        Recently captured
      </h2>
      <ul className="grid gap-2">
        {captures.data.map((card) => (
          <li key={card.id}>
            <CapturedRow card={card} />
          </li>
        ))}
      </ul>
    </section>
  )
}

function CapturedRow({ card }: { card: CapturedCard }) {
  const [editing, setEditing] = useState(false)
  const [front, setFront] = useState(card.front)
  const [back, setBack] = useState(card.back)
  const edit = useEditCapture()
  const remove = useRemoveCapture()

  if (editing) {
    return (
      <form
        aria-label={`Edit ${card.front}`}
        className="grid gap-2 rounded-lg border bg-card p-3"
        onSubmit={async (event) => {
          event.preventDefault()
          try {
            await edit.mutateAsync({ id: card.id, front, back, note: card.note })
            setEditing(false)
          } catch {
            // Shown below.
          }
        }}
      >
        <input aria-label="Front" value={front} onChange={(e) => setFront(e.target.value)} maxLength={500} className={`${fieldClass} h-11`} />
        <input aria-label="Back" value={back} onChange={(e) => setBack(e.target.value)} maxLength={500} className={`${fieldClass} h-11`} />
        <div className="flex gap-2">
          <Button type="submit" className="h-10 px-4" disabled={!front.trim() || !back.trim() || edit.isPending}>
            Save
          </Button>
          <Button type="button" variant="ghost" className="h-10" onClick={() => setEditing(false)}>
            Cancel
          </Button>
        </div>
        {edit.isError && (
          <p role="alert" className="text-sm text-destructive">
            {errorMessage(edit.error)}
          </p>
        )}
      </form>
    )
  }

  return (
    <div className="flex items-center gap-3 rounded-lg border bg-card px-3 py-2">
      <span className="grid flex-1 gap-0.5">
        <span className="font-semibold">{card.front}</span>
        <span className="text-sm text-muted-foreground">
          {card.back} · {card.domainName}
        </span>
      </span>
      <Button variant="ghost" className="h-9" aria-label={`Edit ${card.front}`} onClick={() => setEditing(true)}>
        Edit
      </Button>
      <Button
        variant="ghost"
        className="h-9"
        aria-label={`Remove ${card.front}`}
        onClick={() => remove.mutate(card.id)}
        disabled={remove.isPending}
      >
        Remove
      </Button>
    </div>
  )
}
