export type Theme = 'light' | 'dark'

/** Also read by the inline script of index.html, which sets the theme before the first paint. */
const KEY = 'mindora.theme'

/** Colour of the browser's own interface around the page: the `--background` of each theme. */
const BROWSER_COLORS: Record<Theme, string> = { light: '#f6f7fa', dark: '#121829' }

/** The theme on screen. The `dark` class on the root element is the single source of truth. */
export function currentTheme(): Theme {
  return document.documentElement.classList.contains('dark') ? 'dark' : 'light'
}

export function applyTheme(theme: Theme) {
  document.documentElement.classList.toggle('dark', theme === 'dark')
  document.querySelector('meta[name="theme-color"]')?.setAttribute('content', BROWSER_COLORS[theme])
}

/** Applies the theme and keeps it on this device. */
export function chooseTheme(theme: Theme) {
  applyTheme(theme)
  try {
    globalThis.localStorage?.setItem(KEY, theme)
  } catch {
    // Private browsing or storage disabled: the choice lasts until the page is closed.
  }
}
