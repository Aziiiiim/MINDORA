package dev.mindora.catalog;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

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
		return LessonRef.of(findActive(domainSlug, lessonId));
	}

	public List<LessonRef> getLessons(String domainSlug) {
		LearningDomain domain = domains.getActiveDomain(domainSlug);
		return lessons.findByDomainIdAndArchivedAtIsNull(domain.getId())
			.stream()
			.map(LessonRef::of)
			.toList();
	}

	/** Lessons by database id, archived ones included: for personal data that outlives the content. */
	public Map<UUID, LessonRef> findAllById(Collection<UUID> ids) {
		return lessons.findAllById(ids).stream().map(LessonRef::of).collect(Collectors.toMap(LessonRef::id, Function.identity()));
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

	/** A lesson's database id, for references from other modules, its id from the content files and its title. */
	public record LessonRef(UUID id, String externalId, String title) {

		private static LessonRef of(Lesson lesson) {
			return new LessonRef(lesson.getId(), lesson.getExternalId(), lesson.getTitle());
		}

	}

	record LessonView(LearningDomain domain, Lesson lesson) {
	}

}
