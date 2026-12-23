import { ArrowLeft, ArrowRight, Check } from 'lucide-react'
import type { CSSProperties } from 'react'
import Markdown, { type Components } from 'react-markdown'
import { Link, useParams } from 'react-router'
import remarkGfm from 'remark-gfm'
import { ApiError, errorMessage } from '@/api/client'
import { QueryError } from '@/components/QueryError'
import { Button } from '@/components/ui/button'
import { LessonNotes } from '@/features/notes/LessonNotes'
import { useDomain, useLesson, useProgress, useSetDone, type Lesson } from './api'
import { spineColor } from './domainColor'
import { nextLesson } from './path'
import { rehypeArabic } from '@/lib/arabic'

export function LessonPage() {
  const { slug = '', lessonId = '' } = useParams()
  const lesson = useLesson(slug, lessonId)

  return (
    <article className="mx-auto max-w-prose">
      <Link
        to={`/domains/${slug}`}
        className="mb-6 inline-flex items-center gap-1.5 rounded-sm text-sm text-muted-foreground outline-none hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/50"
      >
        <ArrowLeft aria-hidden className="size-4" />
        {lesson.data?.domainName ?? 'Back to the domain'}
      </Link>

      {lesson.isPending && (
        <p aria-busy="true" className="text-muted-foreground">
          Loading the lesson…
        </p>
      )}

      {lesson.isError &&
        (lesson.error instanceof ApiError && lesson.error.status === 404 ? (
          <p>This lesson doesn’t exist, or is no longer in the content repository.</p>
        ) : (
          <QueryError error={lesson.error} onRetry={() => lesson.refetch()} />
        ))}

      {lesson.isSuccess && <LessonContent lesson={lesson.data} />}
    </article>
  )
}

function LessonContent({ lesson }: { lesson: Lesson }) {
  const color = spineColor(lesson.domainSlug)

  return (
    <>
      <h1 className="mb-8 text-3xl font-bold text-balance md:text-4xl">{lesson.title}</h1>
      <div className="lesson-body" style={{ '--spine': color } as CSSProperties}>
        {/* Raw HTML in the Markdown is not rendered: lessons are text, never markup to execute. */}
        <Markdown remarkPlugins={[remarkGfm]} rehypePlugins={[rehypeArabic]} components={markdownComponents}>
          {lesson.body}
        </Markdown>
      </div>
      <LessonFooter lesson={lesson} />
      <LessonNotes domainSlug={lesson.domainSlug} lessonId={lesson.id} />
    </>
  )
}

const markdownComponents: Components = {
  // Wide tables scroll on their own instead of widening the page on a phone.
  table: ({ node: _node, ...props }) => (
    <div className="lesson-table" tabIndex={0}>
      <table {...props} />
    </div>
  ),
}

function LessonFooter({ lesson }: { lesson: Lesson }) {
  const progress = useProgress(lesson.domainSlug)
  const setDone = useSetDone(lesson.domainSlug, 'lesson', lesson.id)
  const domain = useDomain(lesson.domainSlug)
  const done = progress.data?.completedLessons.includes(lesson.id) ?? false
  const next = domain.data && nextLesson(domain.data, lesson.id)

  return (
    <footer className="mt-12 grid gap-4 border-t pt-6">
      <div className="flex flex-wrap items-center gap-3">
        {done ? (
          <>
            <p className="inline-flex items-center gap-2 font-semibold text-primary">
              <Check aria-hidden className="size-5" /> Lesson done
            </p>
            <Button
              variant="ghost"
              className="h-11"
              onClick={() => setDone.mutate(false)}
              disabled={setDone.isPending}
            >
              Mark as not done
            </Button>
          </>
        ) : (
          <Button
            className="h-11 px-5 text-base"
            onClick={() => setDone.mutate(true)}
            disabled={progress.isPending || setDone.isPending}
          >
            <Check aria-hidden /> Mark as done
          </Button>
        )}
      </div>

      {setDone.isError && (
        <p role="alert" className="text-sm text-destructive">
          {errorMessage(setDone.error)}
        </p>
      )}

      {next && (
        <Link
          to={`/domains/${lesson.domainSlug}/lessons/${next.id}`}
          className="group grid gap-0.5 rounded-lg border p-4 outline-none hover:border-foreground/30 focus-visible:ring-3 focus-visible:ring-ring/50"
        >
          <span className="text-sm text-muted-foreground">Next lesson</span>
          <span className="flex items-center justify-between gap-3 font-semibold">
            {next.title}
            <ArrowRight aria-hidden className="size-4 shrink-0 transition-transform group-hover:translate-x-0.5" />
          </span>
        </Link>
      )}
    </footer>
  )
}
