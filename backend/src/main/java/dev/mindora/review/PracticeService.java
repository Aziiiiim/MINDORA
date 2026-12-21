package dev.mindora.review;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.ErrorResponseException;

import dev.mindora.catalog.CardCatalog;
import dev.mindora.catalog.CardCatalog.ReviewableCard;
import dev.mindora.catalog.DeckCatalog;
import dev.mindora.catalog.PathCatalog;
import dev.mindora.catalog.PathCatalog.ModuleOverview;
import dev.mindora.catalog.PathCatalog.PathOverview;
import dev.mindora.catalog.PathCatalog.StepKind;
import dev.mindora.identity.CurrentUser;
import dev.mindora.progress.ProgressService;
import dev.mindora.review.fsrs.Rating;

/**
 * Free practice (issue #15): a deck's cards, answered as often as the learner wants, outside their
 * schedule. A deck opens entirely, both ways, once a lesson of its module is done; until then, only
 * its cards already met in review are practised, in the directions already met. Answers are logged in
 * {@code practice_log} and never touch {@code card_state}: reviewing a card early would move its due
 * date and skew its FSRS memory model, and a card practised before its first review stays new.
 */
@Service
class PracticeService {

	private final CardCatalog cards;

	private final DeckCatalog decks;

	private final PathCatalog paths;

	private final ProgressService progress;

	private final CardStateRepository states;

	private final PracticeLogRepository log;

	private final CurrentUser currentUser;

	private final Clock clock;

	private final ApplicationEventPublisher events;

	PracticeService(CardCatalog cards, DeckCatalog decks, PathCatalog paths, ProgressService progress,
			CardStateRepository states, PracticeLogRepository log, CurrentUser currentUser, Clock clock,
			ApplicationEventPublisher events) {
		this.cards = cards;
		this.decks = decks;
		this.paths = paths;
		this.progress = progress;
		this.states = states;
		this.log = log;
		this.currentUser = currentUser;
		this.clock = clock;
		this.events = events;
	}

	/** The decks that have cards to practise, in review order, with how many (card, direction) pairs. */
	@Transactional(readOnly = true)
	List<PracticeDeck> decks() {
		Practicable practicable = practicable();
		Map<DeckKey, PracticeDeck> result = new LinkedHashMap<>();
		for (ReviewableCard card : cards.reviewableCards()) {
			int count = practicable.directions(card).size();
			if (count > 0) {
				result.merge(new DeckKey(card.domainSlug(), card.deckId()),
						new PracticeDeck(card.domainSlug(), card.domainName(), card.deckId(), card.deckTitle(), count),
						(a, b) -> new PracticeDeck(a.domainSlug(), a.domainName(), a.deckId(), a.deckTitle(),
								a.cardCount() + b.cardCount()));
			}
		}
		return List.copyOf(result.values());
	}

	/**
	 * The cards to practise in these decks, of any domain, in review order; the client shuffles them.
	 * 404 if one of the decks is unknown.
	 */
	@Transactional(readOnly = true)
	List<PracticeCard> cards(Set<DeckKey> chosenDecks) {
		chosenDecks.forEach(deck -> decks.getDeck(deck.domainSlug(), deck.deckId()));
		Practicable practicable = practicable();
		List<PracticeCard> result = new ArrayList<>();
		for (ReviewableCard card : cards.reviewableCards()) {
			if (!chosenDecks.contains(new DeckKey(card.domainSlug(), card.deckId()))) {
				continue;
			}
			for (Direction direction : practicable.directions(card)) {
				result.add(new PracticeCard(card, direction));
			}
		}
		return result;
	}

	@Transactional
	void answer(UUID cardId, Direction direction, Rating rating, Integer durationMs) {
		ReviewableCard card = cards.findReviewable(cardId)
			.filter(found -> direction == Direction.FORWARD || found.reversible())
			.orElseThrow(() -> new ErrorResponseException(HttpStatus.NOT_FOUND, ProblemDetail
				.forStatusAndDetail(HttpStatus.NOT_FOUND, "No card to practise with id '%s'.".formatted(cardId)), null));
		Instant now = clock.instant();
		log.save(new PracticeLogEntry(currentUser.id(), card.id(), direction, rating, now, durationMs));
		events.publishEvent(new CardPractised(currentUser.id(), card.id(), now, durationMs));
	}

	private Practicable practicable() {
		return new Practicable(startedDecks(), seen());
	}

	/** The decks of the modules in which at least one lesson is done. */
	private Set<DeckKey> startedDecks() {
		Set<DeckKey> started = new HashSet<>();
		for (PathOverview path : paths.activePaths()) {
			Set<String> doneLessons = Set.copyOf(progress.completedLessons(path.domainSlug()));
			for (ModuleOverview module : path.modules()) {
				boolean moduleStarted = module.steps()
					.stream()
					.anyMatch(step -> step.kind() == StepKind.LESSON && doneLessons.contains(step.id()));
				if (moduleStarted) {
					module.steps()
						.stream()
						.filter(step -> step.kind() == StepKind.DECK)
						.forEach(step -> started.add(new DeckKey(path.domainSlug(), step.id())));
				}
			}
		}
		return started;
	}

	private Set<Seen> seen() {
		return states.findByUserId(currentUser.id())
			.stream()
			.map(state -> new Seen(state.getCardId(), state.getDirection()))
			.collect(Collectors.toSet());
	}

	/** Which cards can be practised, and in which directions. */
	private record Practicable(Set<DeckKey> startedDecks, Set<Seen> seen) {

		List<Direction> directions(ReviewableCard card) {
			boolean started = startedDecks.contains(new DeckKey(card.domainSlug(), card.deckId()));
			return Arrays.stream(Direction.values())
				.filter(direction -> direction == Direction.FORWARD || card.reversible())
				.filter(direction -> started || seen.contains(new Seen(card.id(), direction)))
				.toList();
		}

	}

	/** A deck, by its domain and its id from the content files. */
	record DeckKey(String domainSlug, String deckId) {
	}

	private record Seen(UUID cardId, Direction direction) {
	}

	record PracticeDeck(String domainSlug, String domainName, String deckId, String deckTitle, int cardCount) {
	}

	record PracticeCard(ReviewableCard card, Direction direction) {
	}

}
