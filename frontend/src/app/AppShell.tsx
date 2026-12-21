import { NavLink, Outlet } from 'react-router'
import { SettingsMenu } from '@/features/settings/SettingsMenu'
import { cn } from '@/lib/utils'
import { NAV_ITEMS } from './navigation'

/**
 * Responsive layout: a sidebar on wide screens, a bottom tab bar on phones (thumb reach, iPhone PWA).
 */
export function AppShell() {
  return (
    <div className="min-h-dvh md:grid md:grid-cols-[15rem_1fr]">
      <aside className="hidden border-r bg-sidebar md:flex md:flex-col md:gap-10 md:px-5 md:py-8">
        <Wordmark />
        <nav aria-label="Main">
          <ul className="grid gap-1">
            {NAV_ITEMS.map(({ to, label, icon: Icon }) => (
              <li key={to}>
                <NavLink
                  to={to}
                  end={to === '/'}
                  className={({ isActive }) =>
                    cn(
                      'flex items-center gap-3 rounded-md px-3 py-2 text-muted-foreground outline-none',
                      'hover:bg-sidebar-accent hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/50',
                      isActive && 'bg-sidebar-accent font-semibold text-foreground',
                    )
                  }
                >
                  <Icon aria-hidden className="size-5" />
                  {label}
                </NavLink>
              </li>
            ))}
          </ul>
        </nav>
      </aside>

      <div className="relative flex min-h-dvh min-w-0 flex-col">
        <header className="flex items-center justify-between pt-3 pr-3 pl-5 md:absolute md:top-2 md:right-3 md:p-0">
          <div className="md:hidden">
            <Wordmark />
          </div>
          <SettingsMenu />
        </header>

        <main className="w-full max-w-[46rem] flex-1 px-5 pt-6 pb-28 md:px-12 md:py-14">
          <Outlet />
        </main>
      </div>

      <nav
        aria-label="Main"
        className="fixed inset-x-0 bottom-0 border-t bg-card/95 pb-[env(safe-area-inset-bottom)] backdrop-blur md:hidden"
      >
        <ul className="grid grid-cols-5">
          {NAV_ITEMS.map(({ to, label, icon: Icon }) => (
            <li key={to}>
              <NavLink
                to={to}
                end={to === '/'}
                className={({ isActive }) =>
                  cn(
                    'flex min-h-14 flex-col items-center justify-center gap-1 text-xs text-muted-foreground outline-none',
                    'focus-visible:bg-accent',
                    isActive && 'font-semibold text-primary',
                  )
                }
              >
                <Icon aria-hidden className="size-5" />
                {label}
              </NavLink>
            </li>
          ))}
        </ul>
      </nav>
    </div>
  )
}

function Wordmark() {
  return <p className="font-heading text-xl font-bold tracking-tight">Mindora</p>
}
