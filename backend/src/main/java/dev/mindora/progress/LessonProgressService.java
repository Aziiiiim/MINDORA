package dev.mindora.progress;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.mindora.catalog.LessonCatalog;
import dev.mindora.catalog.LessonCatalog.LessonRef;
import dev.mindora.identity.CurrentUser;

@Service
class LessonProgressService {

	private final LessonProgressRepository progress;

	private final LessonCatalog lessons;

	private final CurrentUser currentUser;

	private final Clock clock;

	LessonProgressService(LessonProgressRepository progress, LessonCatalog lessons, CurrentUser currentUser,
			Clock clock) {
		this.progress = progress;
		this.lessons = lessons;
		this.currentUser = currentUser;
		this.clock = clock;
	}

	/** The ids (from the content files) of the domain's lessons that are done, in no particular order. */
	@Transactional(readOnly = true)
	List<String> completedLessons(String domainSlug) {
		Map<UUID, String> externalIds = lessons.getLessons(domainSlug)
			.stream()
			.collect(Collectors.toMap(LessonRef::id, LessonRef::externalId));
		Set<UUID> done = progress.findByUserIdAndLessonIdIn(currentUser.id(), externalIds.keySet())
			.stream()
			.map(LessonProgress::getLessonId)
			.collect(Collectors.toSet());
		return done.stream().map(externalIds::get).sorted().toList();
	}

	@Transactional
	void markDone(String domainSlug, String lessonId) {
		LessonRef lesson = lessons.getLesson(domainSlug, lessonId);
		progress.markDone(UUID.randomUUID(), currentUser.id(), lesson.id(), Instant.now(clock));
	}

	@Transactional
	void markNotDone(String domainSlug, String lessonId) {
		LessonRef lesson = lessons.getLesson(domainSlug, lessonId);
		progress.markNotDone(currentUser.id(), lesson.id());
	}

}
