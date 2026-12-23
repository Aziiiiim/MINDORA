package dev.mindora.review;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.mindora.catalog.CardCatalog;
import dev.mindora.catalog.CardCatalog.ReviewableCard;
import dev.mindora.catalog.PathCatalog;
import dev.mindora.catalog.PathCatalog.ModuleOverview;
import dev.mindora.catalog.PathCatalog.PathOverview;
import dev.mindora.catalog.PathCatalog.StepKind;
import dev.mindora.catalog.PathCatalog.StepOverview;
import dev.mindora.progress.ProgressService;

/**
 * Review (ADR 0010): the learner picks the cards, then goes through them. Nothing is recorded about
 * a card, so this service only says which decks there are and what is in them.
 */
@Service
class ReviewService {

	private final CardCatalog cards;

	private final PathCatalog paths;

	private final ProgressService progress;

	ReviewService(CardCatalog cards, PathCatalog paths, ProgressService progress) {
		this.cards = cards;
		this.paths = paths;
		this.progress = progress;
	}

	/** Every deck that has cards, in the order of the learning paths, with its cards in deck order. */
	@Transactional(readOnly = true)
	List<ReviewDeck> decks() {
		Map<DeckKey, List<ReviewableCard>> cardsByDeck = cards.reviewableCards()
			.stream()
			.collect(Collectors.groupingBy(DeckKey::of, LinkedHashMap::new, Collectors.toList()));
		Set<DeckKey> waiting = decksWaitingForTheirLesson();
		List<ReviewDeck> result = new ArrayList<>();
		cardsByDeck.forEach((key, deckCards) -> {
			ReviewableCard first = deckCards.getFirst();
			result.add(new ReviewDeck(key, first.domainName(), first.deckTitle(), first.reversible(),
					!waiting.contains(key), deckCards));
		});
		return result;
	}

	/** The decks of modules that have lessons, none of which is done yet. */
	private Set<DeckKey> decksWaitingForTheirLesson() {
		Set<DeckKey> waiting = new HashSet<>();
		Set<DeckKey> open = new HashSet<>();
		for (PathOverview path : paths.activePaths()) {
			Set<String> doneLessons = Set.copyOf(progress.completedLessons(path.domainSlug()));
			for (ModuleOverview module : path.modules()) {
				List<String> lessons = stepIds(module, StepKind.LESSON);
				boolean started = lessons.isEmpty() || lessons.stream().anyMatch(doneLessons::contains);
				stepIds(module, StepKind.DECK)
					.forEach(deckId -> (started ? open : waiting).add(new DeckKey(path.domainSlug(), deckId)));
			}
		}
		waiting.removeAll(open);
		return waiting;
	}

	private static List<String> stepIds(ModuleOverview module, StepKind kind) {
		return module.steps().stream().filter(step -> step.kind() == kind).map(StepOverview::id).toList();
	}

	/** A deck, by its domain and its id from the content files. */
	record DeckKey(String domainSlug, String deckId) {

		static DeckKey of(ReviewableCard card) {
			return new DeckKey(card.domainSlug(), card.deckId());
		}

	}

	/**
	 * @param reversible whether its cards can also be shown back first
	 * @param started whether the learner has begun this deck's module
	 */
	record ReviewDeck(DeckKey key, String domainName, String deckTitle, boolean reversible, boolean started,
			List<ReviewableCard> cards) {
	}

}
