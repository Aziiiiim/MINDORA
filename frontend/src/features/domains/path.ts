import type { LearningDomainDetail } from './api'

/** The lesson that follows this one in its learning path, skipping decks. */
export function nextLesson(domain: LearningDomainDetail, lessonId: string) {
  for (const path of domain.paths) {
    const lessons = path.modules.flatMap((module) => module.steps).filter((step) => step.type === 'LESSON')
    const index = lessons.findIndex((step) => step.id === lessonId)
    if (index !== -1) return lessons[index + 1]
  }
  return undefined
}
