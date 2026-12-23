import { describe, expect, it } from 'vitest'
import { hasArabic, readsRightToLeft, textDirection } from './arabic'

describe('hasArabic', () => {
  it('finds Arabic script, the signs of the Warsh text included', () => {
    expect(hasArabic('مَلِكِ يَوْمِ')).toBe(true)
    // U+0874, the alif wasla of the Warsh text, in the Arabic Extended-B block.
    expect(hasArabic('\u0874')).toBe(true)
    expect(hasArabic('Le mot رَبّ veut dire Seigneur.')).toBe(true)
  })

  it('ignores Latin text, accents and transliteration included', () => {
    expect(hasArabic('Louange à Allah, Seigneur de la Création')).toBe(false)
    expect(hasArabic('al-ḥamdu lillāh')).toBe(false)
  })
})

describe('readsRightToLeft', () => {
  it('follows the first letter, whatever comes before it', () => {
    expect(readsRightToLeft('1. مَلِكِ يَوْمِ ࡴ۬لدِّينِ')).toBe(true)
    expect(readsRightToLeft('Le mot رَبّ veut dire Seigneur.')).toBe(false)
    expect(readsRightToLeft('ḥamd : الحمد')).toBe(false)
    expect(readsRightToLeft('42')).toBe(false)
  })
})

describe('textDirection', () => {
  it('sets Arabic right to left and marks it', () => {
    expect(textDirection('رَبِّ')).toEqual({ dir: 'rtl', 'data-arabic': true })
    expect(textDirection('Le mot رَبّ')).toEqual({ dir: undefined, 'data-arabic': true })
    expect(textDirection('Seigneur')).toEqual({ dir: undefined, 'data-arabic': undefined })
  })
})
