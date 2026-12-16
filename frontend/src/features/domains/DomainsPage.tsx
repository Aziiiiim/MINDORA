import { ChevronRight } from 'lucide-react'
import { Link } from 'react-router'
import { PageHeader } from '@/components/PageHeader'
import { QueryError } from '@/components/QueryError'
import { useDomains, type LearningDomain } from './api'
import { spineColor } from './domainColor'

export function DomainsPage() {
  const domains = useDomains()

  return (
    <>
      <PageHeader
        title="Domains"
        description="The subjects you study, each with its own learning path, lessons and cards."
      />

      {domains.isPending && (
        <p aria-busy="true" className="text-muted-foreground">
          Loading domains…
        </p>
      )}

      {domains.isError && <QueryError error={domains.error} onRetry={() => domains.refetch()} />}

      {domains.isSuccess && domains.data.length === 0 && (
        <p className="max-w-prose text-muted-foreground">
          No domains yet. They come from the content repository: add a domain folder there, then restart the backend.
        </p>
      )}

      {domains.isSuccess && domains.data.length > 0 && <DomainShelf domains={domains.data} />}
    </>
  )
}

/** Domains shown like book spines on a shelf: the coloured edge identifies a domain across the app. */
function DomainShelf({ domains }: { domains: LearningDomain[] }) {
  return (
    <ul aria-label="Your domains" className="grid gap-3">
      {domains.map((domain) => (
        <li key={domain.slug}>
          <Link
            to={`/domains/${domain.slug}`}
            className="group relative flex items-center gap-4 overflow-hidden rounded-r-lg border border-l-0 bg-card py-4 pr-4 pl-7 outline-none hover:bg-accent/40 focus-visible:ring-3 focus-visible:ring-ring/50"
          >
            <span
              aria-hidden
              className="absolute inset-y-0 left-0 w-2"
              style={{ backgroundColor: spineColor(domain.slug) }}
            />
            <span className="grid flex-1 gap-1">
              <span className="font-heading text-lg font-semibold">{domain.name}</span>
              {domain.description && <span className="max-w-prose text-muted-foreground">{domain.description}</span>}
            </span>
            <ChevronRight aria-hidden className="size-5 shrink-0 text-muted-foreground group-hover:text-foreground" />
          </Link>
        </li>
      ))}
    </ul>
  )
}
