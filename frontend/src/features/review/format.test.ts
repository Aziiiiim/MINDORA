import { describe, expect, it } from 'vitest'
import { formatInterval, formatNextDue } from './format'

describe('formatInterval', () => {
  it('uses the largest unit that reads naturally', () => {
    expect(formatInterval(30)).toBe('<1m')
    expect(formatInterval(60)).toBe('1m')
    expect(formatInterval(330)).toBe('6m')
    expect(formatInterval(4 * 3600)).toBe('4h')
    expect(formatInterval(8 * 86_400)).toBe('8d')
    expect(formatInterval(75 * 86_400)).toBe('2.5mo')
    expect(formatInterval(500 * 86_400)).toBe('1.4y')
    expect(formatInterval(4000 * 86_400)).toBe('11y')
  })
})

describe('formatNextDue', () => {
  const now = new Date(2026, 2, 2, 9, 0)

  it('counts minutes when the card is due within the hour', () => {
    expect(formatNextDue(new Date(2026, 2, 2, 9, 0, 30).toISOString(), now)).toBe('now')
    expect(formatNextDue(new Date(2026, 2, 2, 9, 12).toISOString(), now)).toBe('in 12 minutes')
  })

  it('names the day otherwise', () => {
    expect(formatNextDue(new Date(2026, 2, 2, 18, 30).toISOString(), now)).toBe('today at 18:30')
    expect(formatNextDue(new Date(2026, 2, 3, 7, 0).toISOString(), now)).toBe('tomorrow')
    expect(formatNextDue(new Date(2026, 2, 10, 9, 0).toISOString(), now)).toBe('on Tue 10 Mar')
  })
})
