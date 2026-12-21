import { ArrowRight, BookOpen, CircleCheck, Layers } from 'lucide-react'
import { Link } from 'react-router'
import { PageHeader } from '@/components/PageHeader'
import { QueryError } from '@/components/QueryError'
import { spineColor } from '@/features/domains/domainColor'
import { useToday, type DayActivity, type PathStanding, type Today } from './api'

export function TodayPage() {
  const today = useToday()

  return (
    <>
      <PageHeader title="Today" />

      {today.isPending && (
        <p aria-busy="true" className="text-muted-foreground">
          Loading your day…
        </p>
      )}
      {today.isError && <QueryError error={today.error} onRetry={() => today.refetch()} />}
      {today.isSuccess && <TodayOverview today={today.data} />}
    </>
  )
}

function TodayOverview({ today }: { today: Today }) {
  return (
    <div className="grid gap-10">
      <ReviewSummary review={today.review} />

      <section aria-labelledby="continue" className="grid gap-4">
        <h2 id="continue" className="text-xl font-semibold">
          Continue
        </h2>
        {today.paths.length === 0 ? (
          <p className="max-w-prose text-muted-foreground">
            No learning path yet. Paths come from the content repository: add a path.yaml to a domain, then restart
            the backend.
          </p>
        ) : (
          <ul className="grid gap-3">
            {today.paths.map((path) => (
              <li key={`${path.domainSlug}-${path.id}`}>
                <PathCard path={path} />
              </li>
            ))}
          </ul>
        )}
      </section>

      <ActivitySummary activity={today.activity} />
    </div>
  )
}

function ReviewSummary({ review }: { review: Today['review'] }) {
  const counts = [
    { label: 'not known', value: review.notKnown },
    { label: 'hard', value: review.hard },
    { label: 'known', value: review.known },
    { label: 'new', value: review.unseen },
    { label: 'mastered', value: review.mastered },
  ].filter(({ value }) => value > 0)

  return (
    <section aria-labelledby="review" className="grid gap-4 rounded-2xl border bg-card p-6">
      <h2 id="review" className="text-xl font-semibold">
        Your cards
      </h2>
      {counts.length === 0 ? (
        <p className="text-muted-foreground">No deck started yet. Finishing a lesson starts the deck of its module.</p>
      ) : (
        <ul className="flex flex-wrap gap-x-6 gap-y-1 text-muted-foreground">
          {counts.map(({ label, value }) => (
            <li key={label}>
              <strong className="font-heading text-3xl font-semibold text-foreground tabular-nums">{value}</strong>{' '}
              {label}
            </li>
          ))}
        </ul>
      )}
      <Link
        to="/review"
        className="inline-flex h-12 items-center justify-center gap-2 justify-self-start rounded-md bg-primary px-6 text-base font-semibold text-primary-foreground outline-none hover:bg-primary/90 focus-visible:ring-3 focus-visible:ring-ring/50"
      >
        Start a session <ArrowRight aria-hidden className="size-4" />
      </Link>
    </section>
  )
}

function PathCard({ path }: { path: PathStanding }) {
  const color = spineColor(path.domainSlug)
  const next = path.next
  const to = next
    ? next.type === 'LESSON'
      ? `/domains/${path.domainSlug}/lessons/${next.id}`
      : `/domains/${path.domainSlug}`
    : `/domains/${path.domainSlug}`

  return (
    <Link
      to={to}
      className="group relative grid gap-3 overflow-hidden rounded-r-lg border border-l-0 bg-card py-4 pr-4 pl-7 outline-none hover:bg-accent/40 focus-visible:ring-3 focus-visible:ring-ring/50"
    >
      <span aria-hidden className="absolute inset-y-0 left-0 w-2" style={{ backgroundColor: color }} />
      <span className="flex flex-wrap items-baseline justify-between gap-x-4 text-sm text-muted-foreground">
        <span>
          {path.domainName} · {path.title}
        </span>
        <span className="tabular-nums">
          {path.doneSteps} of {path.totalSteps} steps
        </span>
      </span>
      <span
        role="progressbar"
        aria-label={`${path.title}: steps done`}
        aria-valuemin={0}
        aria-valuemax={path.totalSteps}
        aria-valuenow={path.doneSteps}
        className="block h-1.5 overflow-hidden rounded-full bg-muted"
      >
        <span
          className="block h-full rounded-full"
          style={{
            width: `${path.totalSteps > 0 ? (100 * path.doneSteps) / path.totalSteps : 0}%`,
            backgroundColor: color,
          }}
        />
      </span>
      {next ? (
        <span className="flex items-center gap-3">
          {next.type === 'LESSON' ? (
            <BookOpen aria-hidden className="size-5 shrink-0 text-muted-foreground" />
          ) : (
            <Layers aria-hidden className="size-5 shrink-0 text-muted-foreground" />
          )}
          <span className="grid flex-1 gap-0.5">
            <span className="font-semibold">{next.title}</span>
            <span className="text-sm text-muted-foreground">
              {next.type === 'LESSON' ? 'Lesson' : 'Deck: learn it, then mark it as done'} · {next.moduleTitle}
            </span>
          </span>
          <ArrowRight
            aria-hidden
            className="size-4 shrink-0 text-muted-foreground transition-transform group-hover:translate-x-0.5"
          />
        </span>
      ) : (
        <span className="flex items-center gap-2 font-semibold text-primary">
          <CircleCheck aria-hidden className="size-5" /> Path complete
        </span>
      )}
    </Link>
  )
}

function ActivitySummary({ activity }: { activity: DayActivity }) {
  const minutes = Math.round(activity.reviewSeconds / 60)
  const completed = activity.lessonsCompleted + activity.decksCompleted
  const nothingYet = activity.reviews === 0 && completed === 0

  return (
    <section aria-labelledby="done-today" className="grid gap-2">
      <h2 id="done-today" className="text-xl font-semibold">
        Done today
      </h2>
      {nothingYet ? (
        <p className="text-muted-foreground">Nothing yet today.</p>
      ) : (
        <ul className="flex flex-wrap gap-x-6 gap-y-1 text-muted-foreground">
          {activity.reviews > 0 && (
            <li>
              <strong className="text-foreground tabular-nums">{activity.reviews}</strong>{' '}
              {activity.reviews === 1 ? 'card reviewed' : 'cards reviewed'}
            </li>
          )}
          {activity.lessonsCompleted > 0 && (
            <li>
              <strong className="text-foreground tabular-nums">{activity.lessonsCompleted}</strong>{' '}
              {activity.lessonsCompleted === 1 ? 'lesson' : 'lessons'} done
            </li>
          )}
          {activity.decksCompleted > 0 && (
            <li>
              <strong className="text-foreground tabular-nums">{activity.decksCompleted}</strong>{' '}
              {activity.decksCompleted === 1 ? 'deck' : 'decks'} done
            </li>
          )}
          {minutes > 0 && (
            <li>
              <strong className="text-foreground tabular-nums">{minutes}</strong> min on cards
            </li>
          )}
        </ul>
      )}
    </section>
  )
}
