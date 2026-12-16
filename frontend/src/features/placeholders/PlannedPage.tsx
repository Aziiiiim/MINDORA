import type { ReactNode } from 'react'
import { PageHeader } from '@/components/PageHeader'

type PlannedPageProps = {
  title: string
  description: string
  children?: ReactNode
}

/** A section that is part of the navigation but not built yet. It says plainly what will live here. */
export function PlannedPage({ title, description, children }: PlannedPageProps) {
  return (
    <>
      <PageHeader title={title} description={description} />
      {children}
    </>
  )
}
