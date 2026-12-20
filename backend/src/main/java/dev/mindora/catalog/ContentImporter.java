package dev.mindora.catalog;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.mindora.catalog.content.ContentSnapshot;
import dev.mindora.catalog.content.ContentSnapshot.CardContent;
import dev.mindora.catalog.content.ContentSnapshot.DeckContent;
import dev.mindora.catalog.content.ContentSnapshot.DomainContent;
import dev.mindora.catalog.content.ContentSnapshot.ItemRef;
import dev.mindora.catalog.content.ContentSnapshot.LessonContent;
import dev.mindora.catalog.content.ContentSnapshot.ModuleContent;
import dev.mindora.catalog.content.ContentSnapshot.PathContent;

/**
 * Makes the database match a {@link ContentSnapshot}, in a single transaction.
 * <p>
 * Items are matched by their ids from the files: existing ones are updated, new ones created, and
 * those missing from the snapshot archived, never deleted, so that progress attached to them
 * survives. Importing the same snapshot twice changes nothing.
 */
@Service
class ContentImporter {

	private final LearningDomainRepository domains;

	private final LessonRepository lessons;

	private final DeckRepository decks;

	private final CardRepository cards;

	private final LearningPathRepository paths;

	private final PathModuleRepository modules;

	private final PathItemRepository items;

	private final Clock clock;

	ContentImporter(LearningDomainRepository domains, LessonRepository lessons, DeckRepository decks,
			CardRepository cards, LearningPathRepository paths, PathModuleRepository modules, PathItemRepository items,
			Clock clock) {
		this.domains = domains;
		this.lessons = lessons;
		this.decks = decks;
		this.cards = cards;
		this.paths = paths;
		this.modules = modules;
		this.items = items;
		this.clock = clock;
	}

	@Transactional
	ImportReport importContent(ContentSnapshot snapshot) {
		Instant now = Instant.now(clock);
		Counter archived = new Counter();
		Map<String, LearningDomain> existing = byKey(domains.findAll(), LearningDomain::getSlug);

		for (DomainContent content : snapshot.domains()) {
			LearningDomain domain = existing.remove(content.id());
			if (domain == null) {
				domain = new LearningDomain(content.id(), now);
			}
			domain.update(content.name(), content.description());
			domain = domains.save(domain);

			Map<String, UUID> lessonIds = importLessons(domain.getId(), content.lessons(), now, archived);
			Map<String, UUID> deckIds = importDecks(domain.getId(), content.decks(), now, archived);
			importPath(domain.getId(), content.path(), lessonIds, deckIds, now, archived);
		}
		existing.values().forEach(domain -> archive(domain.isArchived(), () -> domain.archive(now), archived));

		List<DomainContent> imported = snapshot.domains();
		return new ImportReport(imported.size(), imported.stream().mapToInt(d -> d.lessons().size()).sum(),
				imported.stream().mapToInt(d -> d.decks().size()).sum(),
				imported.stream().flatMap(d -> d.decks().stream()).mapToInt(d -> d.cards().size()).sum(), archived.value);
	}

	private Map<String, UUID> importLessons(UUID domainId, List<LessonContent> contents, Instant now, Counter archived) {
		Map<String, Lesson> existing = byKey(lessons.findByDomainId(domainId), Lesson::getExternalId);
		Map<String, UUID> ids = new HashMap<>();
		for (LessonContent content : contents) {
			Lesson lesson = existing.remove(content.id());
			if (lesson == null) {
				lesson = new Lesson(domainId, content.id());
			}
			lesson.update(content.title(), content.body());
			ids.put(content.id(), lessons.save(lesson).getId());
		}
		existing.values().forEach(lesson -> archive(lesson.isArchived(), () -> lesson.archive(now), archived));
		return ids;
	}

	private Map<String, UUID> importDecks(UUID domainId, List<DeckContent> contents, Instant now, Counter archived) {
		Map<String, Deck> existing = byKey(decks.findByDomainIdAndCapturedFalse(domainId), Deck::getExternalId);
		Map<String, UUID> ids = new HashMap<>();
		for (DeckContent content : contents) {
			Deck deck = existing.remove(content.id());
			if (deck == null) {
				deck = new Deck(domainId, content.id());
			}
			deck.update(content.title(), content.directions());
			UUID deckId = decks.save(deck).getId();
			importCards(deckId, content.cards(), now, archived);
			ids.put(content.id(), deckId);
		}
		existing.values().forEach(deck -> archive(deck.isArchived(), () -> deck.archive(now), archived));
		return ids;
	}

	private void importCards(UUID deckId, List<CardContent> contents, Instant now, Counter archived) {
		Map<String, Card> existing = byKey(cards.findByDeckId(deckId), Card::getExternalId);
		for (int position = 0; position < contents.size(); position++) {
			CardContent content = contents.get(position);
			Card card = existing.remove(content.id());
			if (card == null) {
				card = new Card(deckId, content.id());
			}
			card.update(position, content.front(), content.back(), content.note());
			cards.save(card);
		}
		existing.values().forEach(card -> archive(card.isArchived(), () -> card.archive(now), archived));
	}

	private void importPath(UUID domainId, PathContent content, Map<String, UUID> lessonIds, Map<String, UUID> deckIds,
			Instant now, Counter archived) {
		Map<String, LearningPath> existing = byKey(paths.findByDomainId(domainId), LearningPath::getExternalId);
		if (content != null) {
			LearningPath path = existing.remove(content.id());
			if (path == null) {
				path = new LearningPath(domainId, content.id());
			}
			path.update(content.title(), content.description());
			UUID pathId = paths.save(path).getId();
			rebuildModules(pathId, content.modules(), lessonIds, deckIds);
		}
		existing.values().forEach(path -> archive(path.isArchived(), () -> path.archive(now), archived));
	}

	/** The structure holds no learner state, so it is simply replaced. */
	private void rebuildModules(UUID pathId, List<ModuleContent> contents, Map<String, UUID> lessonIds,
			Map<String, UUID> deckIds) {
		modules.deleteByPathId(pathId);
		for (int position = 0; position < contents.size(); position++) {
			ModuleContent content = contents.get(position);
			UUID moduleId = modules.save(new PathModule(pathId, content.id(), position, content.title())).getId();
			List<ItemRef> refs = content.items();
			for (int itemPosition = 0; itemPosition < refs.size(); itemPosition++) {
				ItemRef ref = refs.get(itemPosition);
				items.save(switch (ref.type()) {
					case LESSON -> PathItem.lesson(moduleId, itemPosition, lessonIds.get(ref.contentId()));
					case DECK -> PathItem.deck(moduleId, itemPosition, deckIds.get(ref.contentId()));
				});
			}
		}
	}

	private static void archive(boolean alreadyArchived, Runnable archive, Counter archived) {
		if (!alreadyArchived) {
			archive.run();
			archived.value++;
		}
	}

	private static <T> Map<String, T> byKey(List<T> entities, Function<T, String> key) {
		return entities.stream().collect(Collectors.toMap(key, Function.identity(), (a, b) -> a, HashMap::new));
	}

	/** What an import did, for the logs. */
	record ImportReport(int domains, int lessons, int decks, int cards, int archived) {
	}

	private static final class Counter {

		private int value;

	}

}
