import { useId, useState } from 'react'
import { PageHeader } from '@/components/PageHeader'
import { QueryError } from '@/components/QueryError'
import { useDomains } from '@/features/domains/api'
import { useCreateNote, useNotes } from './api'
import { NoteEditor } from './NoteEditor'
import { NoteList } from './NoteList'

const ALL = ''

export function NotesPage() {
  const domains = useDomains()
  const [domain, setDomain] = useState(ALL)
  const notes = useNotes(domain === ALL ? {} : { domain })
  const create = useCreateNote()
  const selectId = useId()
  // A new note goes to the selected domain, or to the first one when all are shown.
  const target = domain !== ALL ? domain : domains.data?.[0]?.slug

  return (
    <>
      <PageHeader title="Notes" description="Your own notes on each domain and lesson." />

      {domains.isSuccess && domains.data.length > 0 && (
        <div className="mb-8 grid gap-4">
          <div className="grid gap-1">
            <label htmlFor={selectId} className="text-sm text-muted-foreground">
              Domain
            </label>
            <select
              id={selectId}
              value={domain}
              onChange={(event) => setDomain(event.target.value)}
              className="h-11 rounded-lg border bg-card px-3 text-base outline-none focus-visible:ring-3 focus-visible:ring-ring/50"
            >
              <option value={ALL}>All domains</option>
              {domains.data.map((option) => (
                <option key={option.slug} value={option.slug}>
                  {option.name}
                </option>
              ))}
            </select>
          </div>
          {target && (
            <NoteEditor
              label={`New note on ${domains.data.find((option) => option.slug === target)?.name}`}
              submitLabel="Add note"
              pending={create.isPending}
              error={create.error}
              onSubmit={(body) => create.mutateAsync({ domainSlug: target, lessonId: null, body })}
            />
          )}
        </div>
      )}

      {notes.isPending && (
        <p aria-busy="true" className="text-muted-foreground">
          Loading your notes…
        </p>
      )}
      {notes.isError && <QueryError error={notes.error} onRetry={() => notes.refetch()} />}
      {notes.isSuccess &&
        (notes.data.length === 0 ? (
          <p className="max-w-prose text-muted-foreground">
            No notes yet. Write one here, or at the end of a lesson.
          </p>
        ) : (
          <NoteList notes={notes.data} />
        ))}
    </>
  )
}
