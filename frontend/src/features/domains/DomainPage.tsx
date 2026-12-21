import { ArrowLeft, BookOpen, Check, CircleCheck, Layers } from 'lucide-react'
import { Link, useParams } from 'react-router'
import { ApiError, errorMessage } from '@/api/client'
import { QueryError } from '@/components/QueryError'
import { Button } from '@/components/ui/button'
import { useDomain, useProgress, useSetDone, type LearningDomainDetail, type PathStep } from './api'
import { spineColor } from './domainColor'

export function DomainPage() {
  const { slug = '' } = useParams()
  const domain = useDomain(slug)

  return (
    <>
      <Link
        to="/domains"
        className="mb-6 inline-flex items-center gap-1.5 rounded-sm text-sm text-muted-foreground outline-none hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/50"
      >
        <ArrowLeft aria-hidden className="size-4" /> All domains
      </Link>

      {domain.isPending && (
        <p aria-busy="true" className="text-muted-foreground">
          Loading the domain…
        </p>
      )}

      {domain.isError &&
        (domain.error instanceof ApiError && domain.error.status === 404 ? (
          <p>This domain doesn’t exist, or is no longer in the content repository.</p>
        ) : (
          <QueryError error={domain.error} onRetry={() => domain.refetch()} />
        ))}

      {domain.isSuccess && <DomainOverview domain={domain.data} />}
    </>
  )
}

function DomainOverview({ domain }: { domain: LearningDomainDetail }) {
  const color = spineColor(domain.slug)
  // Progress is secondary here: if it fails to load, the path is still shown, without checkmarks.
  const progress = useProgress(domain.slug)
  const completedLessons = new Set(progress.data?.completedLessons)
  const completedDecks = new Set(progress.data?.completedDecks)

  return (
    <>
      <header className="mb-10 flex gap-5">
        <span aria-hidden className="w-2 shrink-0 rounded-full" style={{ backgroundColor: color }} />
        <div className="grid gap-2 py-1">
          <h1 className="text-3xl font-bold md:text-4xl">{domain.name}</h1>
          {domain.description && <p className="max-w-prose text-muted-foreground">{domain.description}</p>}
        </div>
      </header>

      {domain.paths.length === 0 && (
        <p className="max-w-prose text-muted-foreground">
          This domain has no learning path yet. Add a path.yaml to its folder in the content repository.
        </p>
      )}

      {domain.paths.map((path) => (
        <section key={path.id} aria-labelledby={`path-${path.id}`} className="grid gap-6">
          <div className="grid gap-1">
            <h2 id={`path-${path.id}`} className="text-2xl font-semibold">
              {path.title}
            </h2>
            {path.description && <p className="max-w-prose text-muted-foreground">{path.description}</p>}
          </div>

          <ol className="grid gap-8">
            {path.modules.map((module, index) => (
              <li key={module.id} className="grid gap-3">
                <h3 className="grid gap-0.5">
                  <span className="font-sans text-sm font-normal text-muted-foreground">Module {index + 1}</span>
                  <span className="text-lg font-semibold">{module.title}</span>
                </h3>
                {/* The path line takes the domain's colour, like the spine it belongs to. */}
                <ol className="grid border-l-2 pl-4" style={{ borderColor: color }}>
                  {module.steps.map((step) => (
                    <PathStepRow
                      key={`${step.type}-${step.id}`}
                      step={step}
                      domainSlug={domain.slug}
                      done={step.type === 'LESSON' ? completedLessons.has(step.id) : completedDecks.has(step.id)}
                      progressLoaded={progress.isSuccess}
                    />
                  ))}
                </ol>
              </li>
            ))}
          </ol>
        </section>
      ))}
    </>
  )
}

type PathStepRowProps = { step: PathStep; domainSlug: string; done: boolean; progressLoaded: boolean }

function PathStepRow({ step, domainSlug, done, progressLoaded }: PathStepRowProps) {
  if (step.type === 'DECK') {
    return <DeckRow step={step} domainSlug={domainSlug} done={done} progressLoaded={progressLoaded} />
  }

  return (
    <li className="border-b last:border-b-0">
      <Link
        to={`/domains/${domainSlug}/lessons/${step.id}`}
        className="-mx-2 flex items-center gap-3 rounded-md px-2 py-3 outline-none hover:bg-muted focus-visible:ring-3 focus-visible:ring-ring/50"
      >
        {done ? (
          <CircleCheck aria-hidden className="size-5 shrink-0 text-primary" />
        ) : (
          <BookOpen aria-hidden className="size-5 shrink-0 text-muted-foreground" />
        )}
        <span className="flex-1">{step.title}</span>
        <span className={done ? 'shrink-0 text-sm font-semibold text-primary' : 'shrink-0 text-sm text-muted-foreground'}>
          {done ? 'Done' : 'Lesson'}
        </span>
      </Link>
    </li>
  )
}

/**
 * Decks are reviewed from the Review screen, all domains together. Here the learner decides when a
 * deck is known well enough to move on in the path; its cards stay in review.
 */
function DeckRow({ step, domainSlug, done, progressLoaded }: PathStepRowProps) {
  const setDone = useSetDone(domainSlug, 'deck', step.id)
  const cards = `${step.cardCount} ${step.cardCount === 1 ? 'card' : 'cards'}`

  return (
    <li className="grid gap-1 border-b py-2 last:border-b-0">
      <div className="flex items-center gap-3">
        {done ? (
          <CircleCheck aria-hidden className="size-5 shrink-0 text-primary" />
        ) : (
          <Layers aria-hidden className="size-5 shrink-0 text-muted-foreground" />
        )}
        <Link
          to={`/domains/${domainSlug}/decks/${step.id}`}
          className="grid min-w-0 flex-1 gap-0.5 rounded-md outline-none hover:underline focus-visible:ring-3 focus-visible:ring-ring/50"
        >
          <span>{step.title}</span>
          <span className="text-sm text-muted-foreground">Deck · {cards}</span>
        </Link>
        {progressLoaded && (
          <Button
            variant={done ? 'ghost' : 'outline'}
            className="h-10 shrink-0"
            aria-label={done ? `Mark ${step.title} as not done` : `Mark ${step.title} as done`}
            onClick={() => setDone.mutate(!done)}
            disabled={setDone.isPending}
          >
            {done ? (
              <span className="font-semibold text-primary">Done</span>
            ) : (
              <>
                <Check aria-hidden /> Mark as done
              </>
            )}
          </Button>
        )}
      </div>
      {setDone.isError && (
        <p role="alert" className="text-sm text-destructive">
          {errorMessage(setDone.error)}
        </p>
      )}
    </li>
  )
}
