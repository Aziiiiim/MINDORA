import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, unwrap } from '@/api/client'
import type { components } from '@/api/schema'

export type Note = components['schemas']['NoteResponse']
export type NewNote = components['schemas']['CreateNoteRequest']

/** Which notes to show: all of them, a domain's (its lessons' included) or a lesson's. */
export type NoteFilter = { domain?: string; lesson?: string }

export const NOTE_MAX_LENGTH = 20_000

const notesKey = ['notes']

export function useNotes(filter: NoteFilter = {}) {
  return useQuery({
    queryKey: [...notesKey, filter],
    queryFn: () => unwrap(api.GET('/api/notes', { params: { query: filter } })),
  })
}

export function useCreateNote() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (note: NewNote) => unwrap(api.POST('/api/notes', { body: note })),
    onSettled: () => queryClient.invalidateQueries({ queryKey: notesKey }),
  })
}

export function useEditNote() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, body }: { id: string; body: string }) =>
      unwrap(api.PUT('/api/notes/{id}', { params: { path: { id } }, body: { body } })),
    onSettled: () => queryClient.invalidateQueries({ queryKey: notesKey }),
  })
}

export function useDeleteNote() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => unwrap(api.DELETE('/api/notes/{id}', { params: { path: { id } } })),
    onSettled: () => queryClient.invalidateQueries({ queryKey: notesKey }),
  })
}
