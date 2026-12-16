package dev.mindora.catalog;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.ErrorResponseException;

import dev.mindora.catalog.CardRepository.DeckCardCount;

/** Read access to domains and their learning paths. Content is written only by the {@link ContentImporter}. */
@Service
@Transactional(readOnly = true)
class LearningDomainService {

	private final LearningDomainRepository domains;

	private final LearningPathRepository paths;

	private final PathModuleRepository modules;

	private final PathItemRepository items;

	private final LessonRepository lessons;

	private final DeckRepository decks;

	private final CardRepository cards;

	LearningDomainService(LearningDomainRepository domains, LearningPathRepository paths, PathModuleRepository modules,
			PathItemRepository items, LessonRepository lessons, DeckRepository decks, CardRepository cards) {
		this.domains = domains;
		this.paths = paths;
		this.modules = modules;
		this.items = items;
		this.lessons = lessons;
		this.decks = decks;
		this.cards = cards;
	}

	List<LearningDomain> findAll() {
		return domains.findAllByArchivedAtIsNullOrderByNameAsc();
	}

	DomainDetail getDetail(String slug) {
		LearningDomain domain = domains.findBySlugAndArchivedAtIsNull(slug)
			.orElseThrow(() -> new ErrorResponseException(HttpStatus.NOT_FOUND,
					ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,
							"No learning domain with slug '%s'.".formatted(slug)),
					null));
		List<PathDetail> pathDetails = paths.findByDomainIdAndArchivedAtIsNullOrderByTitleAsc(domain.getId())
			.stream()
			.map(this::toDetail)
			.toList();
		return new DomainDetail(domain, pathDetails);
	}

	/** Loads a path's structure with a fixed number of queries, whatever its size. */
	private PathDetail toDetail(LearningPath path) {
		List<PathModule> pathModules = modules.findByPathIdOrderByPositionAsc(path.getId());
		List<PathItem> pathItems = items
			.findByModuleIdInOrderByPositionAsc(pathModules.stream().map(PathModule::getId).toList());

		Map<UUID, Lesson> lessonsById = byId(
				lessons.findAllById(pathItems.stream().map(PathItem::getLessonId).filter(id -> id != null).toList()),
				Lesson::getId);
		List<UUID> deckIds = pathItems.stream().map(PathItem::getDeckId).filter(id -> id != null).toList();
		Map<UUID, Deck> decksById = byId(decks.findAllById(deckIds), Deck::getId);
		Map<UUID, Long> cardCounts = cards.countActiveCardsByDeck(deckIds)
			.stream()
			.collect(Collectors.toMap(DeckCardCount::getDeckId, DeckCardCount::getCardCount));

		Map<UUID, List<PathItem>> itemsByModule = pathItems.stream()
			.collect(Collectors.groupingBy(PathItem::getModuleId));
		List<ModuleDetail> moduleDetails = pathModules.stream().map(module -> {
			List<StepDetail> steps = itemsByModule.getOrDefault(module.getId(), List.of()).stream().map(item -> {
				if (item.getLessonId() != null) {
					Lesson lesson = lessonsById.get(item.getLessonId());
					return new StepDetail(StepType.LESSON, lesson.getExternalId(), lesson.getTitle(), null);
				}
				Deck deck = decksById.get(item.getDeckId());
				return new StepDetail(StepType.DECK, deck.getExternalId(), deck.getTitle(),
						cardCounts.getOrDefault(deck.getId(), 0L).intValue());
			}).toList();
			return new ModuleDetail(module.getExternalId(), module.getTitle(), steps);
		}).toList();

		return new PathDetail(path.getExternalId(), path.getTitle(), path.getDescription(), moduleDetails);
	}

	private static <T> Map<UUID, T> byId(List<T> entities, Function<T, UUID> id) {
		return entities.stream().collect(Collectors.toMap(id, Function.identity()));
	}

	record DomainDetail(LearningDomain domain, List<PathDetail> paths) {
	}

	record PathDetail(String id, String title, String description, List<ModuleDetail> modules) {
	}

	record ModuleDetail(String id, String title, List<StepDetail> steps) {
	}

	/** {@code cardCount} is set for decks only. */
	record StepDetail(StepType type, String id, String title, Integer cardCount) {
	}

	enum StepType {

		LESSON, DECK

	}

}
