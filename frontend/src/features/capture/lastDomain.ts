const KEY = 'mindora.capture.lastDomain'

/** The domain of the last capture, preselected next time. A convenience only: storage may be unavailable. */
export function readLastDomain(): string | null {
  try {
    return globalThis.localStorage?.getItem(KEY) ?? null
  } catch {
    return null
  }
}

export function rememberLastDomain(slug: string) {
  try {
    globalThis.localStorage?.setItem(KEY, slug)
  } catch {
    // Private browsing or storage disabled: the first domain is preselected instead.
  }
}
