/**
 * Colours for domain "spines", chosen to sit together like books on a shelf.
 * Their values are in index.css, for each theme. Each one keeps at least a 3:1 contrast against the
 * cards and the page, as required for meaningful graphics.
 */
export const SPINE_COLORS = [
  'var(--spine-pandan)',
  'var(--spine-indigo)',
  'var(--spine-saffron)',
  'var(--spine-teak)',
  'var(--spine-plum)',
  'var(--spine-lagoon)',
  'var(--spine-olive)',
  'var(--spine-hibiscus)',
] as const

/** Returns a stable colour for a domain, derived from its slug (FNV-1a hash). */
export function spineColor(slug: string): string {
  let hash = 0x811c9dc5
  for (let i = 0; i < slug.length; i++) {
    hash ^= slug.charCodeAt(i)
    hash = Math.imul(hash, 0x01000193)
  }
  return SPINE_COLORS[(hash >>> 0) % SPINE_COLORS.length]
}
