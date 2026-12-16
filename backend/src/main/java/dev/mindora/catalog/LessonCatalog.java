package dev.mindora.catalog;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lessons as other modules see them: identified by their domain and their id from the content
 * files, and only while they are still in the files. Throws a 404 error response for anything
 * unknown or archived.
 */
@Service
@Transactional(readOnly = true)
public class LessonCatalog {

	private final LearningDomainService domains;

	private final LessonRepository lessons;

	LessonCatalog(LearningDomainService domains, LessonRepository lessons) {
		this.domains = domains;
		this.lessons = lessons;
	}

	public LessonRef getLesson(String domainSlug, String lessonId) {
		Lesson lesson = findActive(domainSlug, lessonId);
		return new LessonRef(lesson.getId(), lesson.getExternalId());
	}

	public List<LessonRef> getLessons(String domainSlug) {
		LearningDomain domain = domains.getActiveDomain(domainSlug);
		return lessons.findByDomainIdAndArchivedAtIsNull(domain.getId())
			.stream()
			.map(lesson -> new LessonRef(lesson.getId(), lesson.getExternalId()))
			.toList();
	}

	LessonView read(String domainSlug, String lessonId) {
		LearningDomain domain = domains.getActiveDomain(domainSlug);
		return new LessonView(domain, findActive(domain, lessonId));
	}

	private Lesson findActive(String domainSlug, String lessonId) {
		return findActive(domains.getActiveDomain(domainSlug), lessonId);
	}

	private Lesson findActive(LearningDomain domain, String lessonId) {
		return lessons.findByDomainIdAndExternalIdAndArchivedAtIsNull(domain.getId(), lessonId)
			.orElseThrow(() -> CatalogErrors.notFound(
					"No lesson '%s' in domain '%s'.".formatted(lessonId, domain.getSlug())));
	}

	/** A lesson's database id, for references from other modules, and its id from the content files. */
	public record LessonRef(UUID id, String externalId) {
	}

	record LessonView(LearningDomain domain, Lesson lesson) {
	}

}
