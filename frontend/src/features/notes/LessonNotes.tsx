import { useCreateNote, useNotes } from './api'
import { NoteEditor } from './NoteEditor'
import { NoteList } from './NoteList'

/** The learner's notes on one lesson, shown at its end. */
export function LessonNotes({ domainSlug, lessonId }: { domainSlug: string; lessonId: string }) {
  const notes = useNotes({ domain: domainSlug, lesson: lessonId })
  const create = useCreateNote()

  return (
    <section aria-labelledby="lesson-notes" className="mt-12 grid gap-4">
      <h2 id="lesson-notes" className="text-xl font-semibold">
        Your notes
      </h2>
      {notes.isSuccess && notes.data.length > 0 && <NoteList notes={notes.data} showContext={false} />}
      <NoteEditor
        label="A note on this lesson"
        submitLabel="Add note"
        pending={create.isPending}
        error={create.error}
        onSubmit={(body) => create.mutateAsync({ domainSlug, lessonId, body })}
      />
    </section>
  )
}
