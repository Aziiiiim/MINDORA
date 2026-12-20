import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { beforeEach, describe, expect, it } from 'vitest'
import { fakeNotesApi } from '@/test/notesApi'
import { renderPage } from '@/test/render'
import { server } from '@/test/server'
import type { Note } from './api'
import { NotesPage } from './NotesPage'

const lessonNote: Note = {
  id: '00000000-0000-0000-0000-0000000000aa',
  body: 'Kamu is informal.\nAnda is polite.',
  domainSlug: 'bahasa-indonesia',
  domainName: 'Bahasa Indonesia',
  lessonId: 'm1-pronouns',
  lessonTitle: 'Pronouns',
  createdAt: '2026-12-01T09:00:00Z',
  updatedAt: '2026-12-01T09:00:00Z',
}

const javaNote: Note = {
  ...lessonNote,
  id: '00000000-0000-0000-0000-0000000000bb',
  body: 'Read about virtual threads.',
  domainSlug: 'java',
  domainName: 'Java',
  lessonId: null,
  lessonTitle: null,
}

describe('NotesPage', () => {
  beforeEach(() => {
    server.use(
      http.get('*/api/domains', () =>
        HttpResponse.json([
          { slug: 'bahasa-indonesia', name: 'Bahasa Indonesia', description: null },
          { slug: 'java', name: 'Java', description: null },
        ]),
      ),
    )
  })

  it('lists the notes, with the domain and lesson they are about', async () => {
    fakeNotesApi([lessonNote, javaNote])

    renderPage(<NotesPage />)

    const notes = await screen.findAllByRole('article', { name: 'Note' })
    expect(notes).toHaveLength(2)
    expect(within(notes[0]).getByRole('link', { name: 'Pronouns' })).toHaveAttribute(
      'href',
      '/domains/bahasa-indonesia/lessons/m1-pronouns',
    )
    expect(within(notes[0]).getByText(/Kamu is informal/)).toHaveTextContent('Kamu is informal. Anda is polite.')
  })

  it('filters by domain', async () => {
    fakeNotesApi([lessonNote, javaNote])
    const user = userEvent.setup()

    renderPage(<NotesPage />)

    await user.selectOptions(await screen.findByLabelText('Domain'), 'java')

    expect(await screen.findByText('Read about virtual threads.')).toBeInTheDocument()
    expect(screen.queryByText(/Kamu is informal/)).not.toBeInTheDocument()
  })

  it('adds a note to the selected domain', async () => {
    const api = fakeNotesApi()
    const user = userEvent.setup()

    renderPage(<NotesPage />)

    await user.selectOptions(await screen.findByLabelText('Domain'), 'java')
    await user.type(screen.getByLabelText('New note on Java'), 'Records are final.')
    await user.click(screen.getByRole('button', { name: 'Add note' }))

    expect(await screen.findByText('Records are final.')).toBeInTheDocument()
    expect(api.notes()[0]).toMatchObject({ domainSlug: 'java', lessonId: null, body: 'Records are final.' })
    expect(screen.getByLabelText('New note on Java')).toHaveValue('')
  })

  it('does not add a blank note', async () => {
    fakeNotesApi()
    const user = userEvent.setup()

    renderPage(<NotesPage />)

    await user.type(await screen.findByLabelText('New note on Bahasa Indonesia'), '   ')
    expect(screen.getByRole('button', { name: 'Add note' })).toBeDisabled()
  })

  it('edits a note', async () => {
    const api = fakeNotesApi([javaNote])
    const user = userEvent.setup()

    renderPage(<NotesPage />)

    const note = await screen.findByRole('article', { name: 'Note' })
    await user.click(within(note).getByRole('button', { name: 'Edit' }))
    const editor = within(note).getByLabelText('Edit the note')
    await user.clear(editor)
    await user.type(editor, 'Read JEP 444.')
    await user.click(within(note).getByRole('button', { name: 'Save' }))

    expect(await screen.findByText('Read JEP 444.')).toBeInTheDocument()
    expect(api.notes()[0].body).toBe('Read JEP 444.')
  })

  it('asks before deleting a note', async () => {
    const api = fakeNotesApi([javaNote])
    const user = userEvent.setup()

    renderPage(<NotesPage />)

    const note = await screen.findByRole('article', { name: 'Note' })
    await user.click(within(note).getByRole('button', { name: 'Delete' }))
    await user.click(within(note).getByRole('button', { name: 'Keep' }))
    expect(api.notes()).toHaveLength(1)

    await user.click(within(note).getByRole('button', { name: 'Delete' }))
    await user.click(within(note).getByRole('button', { name: 'Delete' }))

    expect(await screen.findByText(/No notes yet/)).toBeInTheDocument()
    expect(api.notes()).toHaveLength(0)
  })
})
