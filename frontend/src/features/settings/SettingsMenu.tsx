import { Check, Moon, Settings, Sun } from 'lucide-react'
import { DropdownMenu } from 'radix-ui'
import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { chooseTheme, currentTheme, type Theme } from './theme'

const THEMES = [
  { value: 'light', label: 'Light', icon: Sun },
  { value: 'dark', label: 'Dark', icon: Moon },
] as const

export function SettingsMenu() {
  const [theme, setTheme] = useState(currentTheme)

  const onThemeChange = (value: string) => {
    chooseTheme(value as Theme)
    setTheme(value as Theme)
  }

  return (
    // Keys pressed here must not reach the page's shortcuts: on a flashcard, 1 to 4 rate the card.
    <div onKeyDown={(event) => event.stopPropagation()}>
      <DropdownMenu.Root>
        <DropdownMenu.Trigger asChild>
          <Button variant="ghost" className="size-11 text-muted-foreground" aria-label="Settings">
            <Settings aria-hidden className="size-5" />
          </Button>
        </DropdownMenu.Trigger>
        <DropdownMenu.Portal>
          <DropdownMenu.Content
            align="end"
            sideOffset={4}
            className="z-50 min-w-48 rounded-lg border bg-popover p-1.5 text-popover-foreground shadow-lg"
          >
            <DropdownMenu.Label className="px-2.5 py-1.5 text-sm text-muted-foreground">Appearance</DropdownMenu.Label>
            <DropdownMenu.RadioGroup value={theme} onValueChange={onThemeChange} aria-label="Appearance">
              {THEMES.map(({ value, label, icon: Icon }) => (
                <DropdownMenu.RadioItem
                  key={value}
                  value={value}
                  className="flex min-h-11 cursor-default items-center gap-3 rounded-md px-2.5 outline-none select-none data-highlighted:bg-accent"
                >
                  <Icon aria-hidden className="size-5 text-muted-foreground" />
                  <span className="flex-1">{label}</span>
                  <DropdownMenu.ItemIndicator>
                    <Check aria-hidden className="size-4 text-primary" />
                  </DropdownMenu.ItemIndicator>
                </DropdownMenu.RadioItem>
              ))}
            </DropdownMenu.RadioGroup>
          </DropdownMenu.Content>
        </DropdownMenu.Portal>
      </DropdownMenu.Root>
    </div>
  )
}
