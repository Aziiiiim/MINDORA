import { CalendarCheck, Layers, Library, NotebookPen, SquarePlus, type LucideIcon } from 'lucide-react'

export type NavItem = {
  to: string
  label: string
  icon: LucideIcon
}

/**
 * Top-level sections, in the order they appear in the sidebar and the mobile tab bar. Capture is a
 * tab so that a new word can be noted in two taps; Progress stays out until it has content.
 */
export const NAV_ITEMS: readonly NavItem[] = [
  { to: '/', label: 'Today', icon: CalendarCheck },
  { to: '/review', label: 'Review', icon: Layers },
  { to: '/capture', label: 'Capture', icon: SquarePlus },
  { to: '/domains', label: 'Domains', icon: Library },
  { to: '/notes', label: 'Notes', icon: NotebookPen },
]
