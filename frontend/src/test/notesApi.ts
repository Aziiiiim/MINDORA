import { http, HttpResponse } from 'msw'
import type { NewNote, Note } from '@/features/notes/api'
import { server } from './server'

/** An in-memory notes API, so that tests can create, edit and delete notes as in the app. */
export function fakeNotesApi(initial: Note[] = []) {
  let notes = [...initial]
  let nextId = 1

  server.use(
    http.get('*/api/notes', ({ request }) => {
      const url = new URL(request.url)
      const domain = url.searchParams.get('domain')
      const lesson = url.searchParams.get('lesson')
      return HttpResponse.json(
        notes.filter((note) => (!domain || note.domainSlug === domain) && (!lesson || note.lessonId === lesson)),
      )
    }),
    http.post('*/api/notes', async ({ request }) => {
      const body = (await request.json()) as NewNote
      const now = new Date().toISOString()
      const note: Note = {
        id: `00000000-0000-0000-0000-${String(nextId++).padStart(12, '0')}`,
        body: body.body,
        domainSlug: body.domainSlug,
        domainName: body.domainSlug,
        lessonId: body.lessonId ?? null,
        lessonTitle: body.lessonId ?? null,
        createdAt: now,
        updatedAt: now,
      }
      notes = [note, ...notes]
      return HttpResponse.json(note, { status: 201 })
    }),
    http.put('*/api/notes/:id', async ({ params, request }) => {
      const { body } = (await request.json()) as { body: string }
      notes = notes.map((note) => (note.id === params.id ? { ...note, body } : note))
      return HttpResponse.json(notes.find((note) => note.id === params.id))
    }),
    http.delete('*/api/notes/:id', ({ params }) => {
      notes = notes.filter((note) => note.id !== params.id)
      return new HttpResponse(null, { status: 204 })
    }),
  )

  return { notes: () => notes }
}
