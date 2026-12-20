import { useId, useState, type FormEvent } from 'react'
import { errorMessage } from '@/api/client'
import { Button } from '@/components/ui/button'
import { NOTE_MAX_LENGTH } from './api'

type NoteEditorProps = {
  label: string
  initialBody?: string
  submitLabel: string
  pending: boolean
  error: unknown
  onSubmit: (body: string) => Promise<unknown>
  onCancel?: () => void
}

/** A plain-text note: line breaks are kept, nothing else is formatted. */
export function NoteEditor({ label, initialBody = '', submitLabel, pending, error, onSubmit, onCancel }: NoteEditorProps) {
  const [body, setBody] = useState(initialBody)
  const id = useId()
  const blank = body.trim() === ''

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (blank || pending) return
    try {
      await onSubmit(body)
      if (!initialBody) setBody('')
    } catch {
      // Shown below from the mutation's error; the text stays so that nothing is lost.
    }
  }

  return (
    <form onSubmit={submit} className="grid gap-2">
      <label htmlFor={id} className="sr-only">
        {label}
      </label>
      <textarea
        id={id}
        value={body}
        onChange={(event) => setBody(event.target.value)}
        maxLength={NOTE_MAX_LENGTH}
        rows={3}
        placeholder={label}
        className="min-h-24 w-full resize-y rounded-lg border bg-card px-3 py-2 text-base outline-none placeholder:text-muted-foreground focus-visible:ring-3 focus-visible:ring-ring/50"
      />
      <div className="flex flex-wrap items-center gap-2">
        <Button type="submit" className="h-10 px-4" disabled={blank || pending}>
          {submitLabel}
        </Button>
        {onCancel && (
          <Button type="button" variant="ghost" className="h-10" onClick={onCancel}>
            Cancel
          </Button>
        )}
      </div>
      {error != null && (
        <p role="alert" className="text-sm text-destructive">
          {errorMessage(error)}
        </p>
      )}
    </form>
  )
}
