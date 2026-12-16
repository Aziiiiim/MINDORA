import { Plus } from 'lucide-react'
import { errorMessage } from '@/api/client'
import { Button } from '@/components/ui/button'
import { PageHeader } from '@/components/PageHeader'
import { AddDomainDialog } from './AddDomainDialog'
import { useDomains, type LearningDomain } from './api'
import { spineColor } from './domainColor'

export function DomainsPage() {
  const domains = useDomains()

  return (
    <>
      <PageHeader
        title="Domains"
        description="The subjects you study. Each one will have its own learning path, cards and notes."
        action={
          <AddDomainDialog
            trigger={
              <Button className="h-10 px-4">
                <Plus aria-hidden /> Add domain
              </Button>
            }
          />
        }
      />

      {domains.isPending && (
        <p aria-busy="true" className="text-muted-foreground">
          Loading domains…
        </p>
      )}

      {domains.isError && (
        <div role="alert" className="grid justify-items-start gap-3">
          <p>{errorMessage(domains.error)}</p>
          <Button variant="outline" onClick={() => domains.refetch()}>
            Try again
          </Button>
        </div>
      )}

      {domains.isSuccess && domains.data.length === 0 && (
        <p className="max-w-prose text-muted-foreground">
          No domains yet. Add the first subject you want to study to start building its learning path.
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
        <li
          key={domain.id}
          className="relative overflow-hidden rounded-r-lg border border-l-0 bg-card py-4 pr-5 pl-7"
        >
          <span
            aria-hidden
            className="absolute inset-y-0 left-0 w-2"
            style={{ backgroundColor: spineColor(domain.slug) }}
          />
          <h2 className="text-lg font-semibold">{domain.name}</h2>
          {domain.description && <p className="mt-1 max-w-prose text-muted-foreground">{domain.description}</p>}
        </li>
      ))}
    </ul>
  )
}
