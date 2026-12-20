import { useState } from 'react'
import { Link } from 'react-router'
import { errorMessage } from '@/api/client'
import { Button } from '@/components/ui/button'
import { useDeleteNote, useEditNote, type Note } from './api'
import { NoteEditor } from './NoteEditor'

type NoteListProps = {
  notes: Note[]
  /** Whether to say which domain and lesson each note is about (not needed on a lesson's own page). */
  showContext?: boolean
}

export function NoteList({ notes, showContext = true }: NoteListProps) {
  return (
    <ul className="grid gap-3">
      {notes.map((note) => (
        <li key={note.id}>
          <NoteItem note={note} showContext={showContext} />
        </li>
      ))}
    </ul>
  )
}

function NoteItem({ note, showContext }: { note: Note; showContext: boolean }) {
  const [editing, setEditing] = useState(false)
  const [confirmingDelete, setConfirmingDelete] = useState(false)
  const edit = useEditNote()
  const remove = useDeleteNote()

  return (
    <article aria-label="Note" className="grid gap-3 rounded-lg border bg-card p-4">
      {showContext && (
        <p className="text-sm text-muted-foreground">
          <Link to={`/domains/${note.domainSlug}`} className="hover:text-foreground hover:underline">
            {note.domainName}
          </Link>
          {note.lessonId && (
            <>
              {' · '}
              <Link
                to={`/domains/${note.domainSlug}/lessons/${note.lessonId}`}
                className="hover:text-foreground hover:underline"
              >
                {note.lessonTitle}
              </Link>
            </>
          )}
        </p>
      )}

      {editing ? (
        <NoteEditor
          label="Edit the note"
          initialBody={note.body}
          submitLabel="Save"
          pending={edit.isPending}
          error={edit.error}
          onSubmit={async (body) => {
            await edit.mutateAsync({ id: note.id, body })
            setEditing(false)
          }}
          onCancel={() => {
            edit.reset()
            setEditing(false)
          }}
        />
      ) : (
        <p className="whitespace-pre-wrap">{note.body}</p>
      )}

      {!editing && (
        <div className="flex flex-wrap items-center gap-2 text-sm text-muted-foreground">
          <time dateTime={note.updatedAt} className="mr-auto">
            {formatNoteDate(note.updatedAt)}
          </time>
          {confirmingDelete ? (
            <>
              <span>Delete this note?</span>
              <Button variant="destructive" className="h-9" onClick={() => remove.mutate(note.id)} disabled={remove.isPending}>
                Delete
              </Button>
              <Button variant="ghost" className="h-9" onClick={() => setConfirmingDelete(false)}>
                Keep
              </Button>
            </>
          ) : (
            <>
              <Button variant="ghost" className="h-9" onClick={() => setEditing(true)}>
                Edit
              </Button>
              <Button variant="ghost" className="h-9" onClick={() => setConfirmingDelete(true)}>
                Delete
              </Button>
            </>
          )}
        </div>
      )}
      {remove.isError && (
        <p role="alert" className="text-sm text-destructive">
          {errorMessage(remove.error)}
        </p>
      )}
    </article>
  )
}

function formatNoteDate(iso: string): string {
  return new Date(iso).toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' })
}
