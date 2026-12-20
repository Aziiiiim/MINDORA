package dev.mindora.progress;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.mindora.catalog.DeckCatalog;
import dev.mindora.catalog.DeckCatalog.DeckRef;
import dev.mindora.catalog.LessonCatalog;
import dev.mindora.catalog.LessonCatalog.LessonRef;
import dev.mindora.identity.CurrentUser;

/**
 * Lessons and decks marked as done. Progress references them by database id; it is reported with
 * their ids from the content files, and only for items still in the files. Other modules may read it;
 * only this module changes it.
 */
@Service
public class ProgressService {

	private final LessonProgressRepository lessonProgress;

	private final DeckProgressRepository deckProgress;

	private final LessonCatalog lessons;

	private final DeckCatalog decks;

	private final CurrentUser currentUser;

	private final Clock clock;

	private final ApplicationEventPublisher events;

	ProgressService(LessonProgressRepository lessonProgress, DeckProgressRepository deckProgress,
			LessonCatalog lessons, DeckCatalog decks, CurrentUser currentUser, Clock clock,
			ApplicationEventPublisher events) {
		this.lessonProgress = lessonProgress;
		this.deckProgress = deckProgress;
		this.lessons = lessons;
		this.decks = decks;
		this.currentUser = currentUser;
		this.clock = clock;
		this.events = events;
	}

	/** The ids (from the content files) of the domain's lessons that are done, sorted. */
	@Transactional(readOnly = true)
	public List<String> completedLessons(String domainSlug) {
		Map<UUID, String> externalIds = lessons.getLessons(domainSlug)
			.stream()
			.collect(Collectors.toMap(LessonRef::id, LessonRef::externalId));
		List<UUID> done = lessonProgress.findByUserIdAndLessonIdIn(currentUser.id(), externalIds.keySet())
			.stream()
			.map(LessonProgress::getLessonId)
			.toList();
		return sortedExternalIds(done, externalIds);
	}

	/** The ids (from the content files) of the domain's decks that are done, sorted. */
	@Transactional(readOnly = true)
	public List<String> completedDecks(String domainSlug) {
		Map<UUID, String> externalIds = decks.getDecks(domainSlug)
			.stream()
			.collect(Collectors.toMap(DeckRef::id, DeckRef::externalId));
		List<UUID> done = deckProgress.findByUserIdAndDeckIdIn(currentUser.id(), externalIds.keySet())
			.stream()
			.map(DeckProgress::getDeckId)
			.toList();
		return sortedExternalIds(done, externalIds);
	}

	@Transactional
	void markLessonDone(String domainSlug, String lessonId) {
		LessonRef lesson = lessons.getLesson(domainSlug, lessonId);
		Instant now = Instant.now(clock);
		if (lessonProgress.markDone(UUID.randomUUID(), currentUser.id(), lesson.id(), now) == 1) {
			events.publishEvent(new LessonCompleted(currentUser.id(), lesson.id(), now));
		}
	}

	@Transactional
	void markLessonNotDone(String domainSlug, String lessonId) {
		LessonRef lesson = lessons.getLesson(domainSlug, lessonId);
		lessonProgress.markNotDone(currentUser.id(), lesson.id());
	}

	@Transactional
	void markDeckDone(String domainSlug, String deckId) {
		DeckRef deck = decks.getDeck(domainSlug, deckId);
		Instant now = Instant.now(clock);
		if (deckProgress.markDone(UUID.randomUUID(), currentUser.id(), deck.id(), now) == 1) {
			events.publishEvent(new DeckCompleted(currentUser.id(), deck.id(), now));
		}
	}

	@Transactional
	void markDeckNotDone(String domainSlug, String deckId) {
		DeckRef deck = decks.getDeck(domainSlug, deckId);
		deckProgress.markNotDone(currentUser.id(), deck.id());
	}

	private static List<String> sortedExternalIds(Collection<UUID> ids, Map<UUID, String> externalIds) {
		return ids.stream().map(externalIds::get).sorted().toList();
	}

}
