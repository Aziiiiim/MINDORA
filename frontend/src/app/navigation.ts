import { CalendarCheck, Layers, Library, NotebookPen, TrendingUp, type LucideIcon } from 'lucide-react'

export type NavItem = {
  to: string
  label: string
  icon: LucideIcon
}

/** Top-level sections, in the order they appear in the sidebar and the mobile tab bar. */
export const NAV_ITEMS: readonly NavItem[] = [
  { to: '/', label: 'Today', icon: CalendarCheck },
  { to: '/review', label: 'Review', icon: Layers },
  { to: '/domains', label: 'Domains', icon: Library },
  { to: '/notes', label: 'Notes', icon: NotebookPen },
  { to: '/progress', label: 'Progress', icon: TrendingUp },
]
