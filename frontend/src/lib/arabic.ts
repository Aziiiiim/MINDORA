import type { Element, ElementContent, Root } from 'hast'

/**
 * Arabic script: the basic block, its supplement, Extended-A and -B (where the Warsh text of the
 * Qur'an has its signs) and the presentation forms. Keep in step with the `unicode-range` of the
 * Qur'anic font in index.css.
 */
const ARABIC = /[\u0600-\u06FF\u0750-\u077F\u0870-\u08FF\uFB50-\uFDFF\uFE70-\uFEFF]/

/** A letter of either script: what decides the direction of a text, as its first such letter. */
const LETTER = /[A-Za-z\u00C0-\u024F\u1E00-\u1EFF\u0600-\u06FF\u0750-\u077F\u0870-\u08FF\uFB50-\uFDFF\uFE70-\uFEFF]/

export function hasArabic(text: string): boolean {
  return ARABIC.test(text)
}

/** Whether a text starts, letters only, in Arabic: an Arabic verse, not French quoting a word. */
export function readsRightToLeft(text: string): boolean {
  const first = LETTER.exec(text)
  return first !== null && ARABIC.test(first[0])
}

/**
 * Attributes for a piece of text that may be Arabic: an Arabic verse reads right to left while
 * French with one Arabic word stays left to right, and `data-arabic` gives Arabic room for its vowel
 * marks (see index.css). The direction is decided here rather than with `dir="auto"`, which skips
 * nested elements that have their own `dir`: a quoted Arabic verse would keep its quote mark on the
 * left.
 */
export function textDirection(text: string) {
  return {
    dir: readsRightToLeft(text) ? ('rtl' as const) : undefined,
    'data-arabic': hasArabic(text) || undefined,
  }
}

const BLOCKS = new Set(['p', 'ul', 'ol', 'li', 'h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'blockquote', 'td', 'th'])

type Direction = 'ltr' | 'rtl'

/**
 * Rehype plugin for lessons: gives each block of text its direction and marks Arabic, as
 * `textDirection` does, so that Arabic needs nothing special in the Markdown. A block only gets a
 * `dir` where it differs from its parent's: a French item in an Arabic list turns back to left to
 * right.
 */
export function rehypeArabic() {
  return (tree: Root) => {
    visit(tree.children, 'ltr')
  }
}

function visit(nodes: (Root['children'][number] | ElementContent)[], inherited: Direction) {
  for (const node of nodes) {
    if (node.type !== 'element') continue
    let direction = inherited
    if (BLOCKS.has(node.tagName)) {
      const text = textOf(node)
      direction = readsRightToLeft(text) ? 'rtl' : 'ltr'
      if (direction !== inherited) node.properties.dir = direction
      if (hasArabic(text)) node.properties.dataArabic = true
    }
    visit(node.children, direction)
  }
}

function textOf(node: Element): string {
  return node.children
    .map((child) => (child.type === 'text' ? child.value : child.type === 'element' ? textOf(child) : ''))
    .join('')
}
