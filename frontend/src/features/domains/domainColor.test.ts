import { describe, expect, it } from 'vitest'
import { SPINE_COLORS, spineColor } from './domainColor'

describe('spineColor', () => {
  it('always gives the same colour to the same domain', () => {
    expect(spineColor('bahasa-indonesia')).toBe(spineColor('bahasa-indonesia'))
  })

  it('picks colours from the spine palette', () => {
    const slugs = ['bahasa-indonesia', 'software-engineering', 'islam-quran', 'finance-trading', '', 'x']
    for (const slug of slugs) {
      expect(SPINE_COLORS).toContain(spineColor(slug))
    }
  })

  it('spreads different domains across the palette', () => {
    const colors = new Set(Array.from({ length: 50 }, (_, i) => spineColor(`domain-${i}`)))
    expect(colors.size).toBeGreaterThan(SPINE_COLORS.length / 2)
  })
})
