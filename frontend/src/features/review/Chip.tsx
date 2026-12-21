import type { ReactNode } from 'react'

type ChipProps = {
  type: 'radio' | 'checkbox'
  name: string
  checked: boolean
  onChange: () => void
  children: ReactNode
}

/** A native radio button or checkbox, drawn as a button. */
export function Chip({ children, ...input }: ChipProps) {
  return (
    <label className="relative grid h-11 min-w-12 cursor-pointer place-items-center rounded-lg border bg-card px-4 hover:bg-accent/40 has-checked:border-primary has-checked:bg-primary/10 has-checked:font-semibold has-checked:text-primary has-focus-visible:ring-3 has-focus-visible:ring-ring/50">
      <input {...input} className="sr-only" />
      <span>{children}</span>
    </label>
  )
}
