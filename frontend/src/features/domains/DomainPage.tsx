import { ArrowLeft, BookOpen, Layers } from 'lucide-react'
import { Link, useParams } from 'react-router'
import { ApiError } from '@/api/client'
import { QueryError } from '@/components/QueryError'
import { useDomain, type LearningDomainDetail, type PathStep } from './api'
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
                    <PathStepRow key={`${step.type}-${step.id}`} step={step} />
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

function PathStepRow({ step }: { step: PathStep }) {
  const isLesson = step.type === 'LESSON'
  const Icon = isLesson ? BookOpen : Layers

  return (
    <li className="flex items-center gap-3 border-b py-3 last:border-b-0">
      <Icon aria-hidden className="size-5 shrink-0 text-muted-foreground" />
      <span className="flex-1">{step.title}</span>
      <span className="shrink-0 text-sm text-muted-foreground">
        {isLesson ? 'Lesson' : `${step.cardCount} ${step.cardCount === 1 ? 'card' : 'cards'}`}
      </span>
    </li>
  )
}
