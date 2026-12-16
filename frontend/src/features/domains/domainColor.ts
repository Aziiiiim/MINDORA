/**
 * Colours for domain "spines", chosen to sit together like books on a shelf.
 * Each one keeps at least a 3:1 contrast against white, as required for meaningful graphics.
 */
export const SPINE_COLORS = [
  '#0e7c66', // pandan
  '#3d4fc4', // indigo
  '#b07607', // saffron
  '#8a4b2a', // teak
  '#8e3a7e', // plum
  '#1c7fa6', // lagoon
  '#5f6d1b', // olive
  '#c2415b', // hibiscus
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
