package dev.mindora.review;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;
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
import dev.mindora.catalog.DeckCatalog.DeckRef;
import dev.mindora.catalog.PathCatalog;
import dev.mindora.catalog.PathCatalog.ModuleOverview;
import dev.mindora.catalog.PathCatalog.PathOverview;
import dev.mindora.catalog.PathCatalog.StepKind;
import dev.mindora.catalog.PathCatalog.StepOverview;
import dev.mindora.identity.CurrentUser;
import dev.mindora.progress.ProgressService;

/**
 * Review on demand (ADR 0009): the learner chooses the decks, the kind of cards and how many, and says
 * how well they know each one. Nothing depends on the date. How cards come back within a session is
 * the client's business: this service draws them and remembers their status.
 */
@Service
class ReviewService {

	private final CardStateRepository states;

	private final ReviewLogRepository log;

	private final CardCatalog cards;

	private final DeckCatalog decks;

	private final PathCatalog paths;

	private final ProgressService progress;

	private final CurrentUser currentUser;

	private final Clock clock;

	private final ApplicationEventPublisher events;

	ReviewService(CardStateRepository states, ReviewLogRepository log, CardCatalog cards, DeckCatalog decks,
			PathCatalog paths, ProgressService progress, CurrentUser currentUser, Clock clock,
			ApplicationEventPublisher events) {
		this.states = states;
		this.log = log;
		this.cards = cards;
		this.decks = decks;
		this.paths = paths;
		this.progress = progress;
		this.currentUser = currentUser;
		this.clock = clock;
		this.events = events;
	}

	/** Every deck that has cards, in the order of the learning paths, with how many cards have each status. */
	@Transactional(readOnly = true)
	List<DeckOverview> decks() {
		Map<UUID, CardStatus> statuses = statuses();
		Map<DeckKey, List<ReviewableCard>> cardsByDeck = cards.reviewableCards()
			.stream()
			.collect(Collectors.groupingBy(DeckKey::of, LinkedHashMap::new, Collectors.toList()));
		Set<DeckKey> waiting = decksWaitingForTheirLesson();
		List<DeckOverview> result = new ArrayList<>();
		cardsByDeck.forEach((key, deckCards) -> {
			Map<CardStatus, Integer> counts = new EnumMap<>(CardStatus.class);
			deckCards.forEach(card -> counts.merge(statusOf(card, statuses), 1, Integer::sum));
			boolean answered = counts.getOrDefault(CardStatus.NEW, 0) < deckCards.size();
			ReviewableCard first = deckCards.getFirst();
			result.add(new DeckOverview(key, first.domainName(), first.deckTitle(), answered || !waiting.contains(key),
					counts));
		});
		return result;
	}

	/** A deck's cards in deck order, with their status. 404 for an unknown deck. */
	@Transactional(readOnly = true)
	DeckCards deck(DeckKey key) {
		DeckRef deck = decks.getDeck(key.domainSlug(), key.deckId());
		return new DeckCards(deck.domainName(), deck.title(), cardsOf(Set.of(key)));
	}

	/**
	 * Draws the cards of a session, each one in a single direction. Cards of one-way decks are always
	 * asked front first. 404 if one of the decks is unknown.
	 */
	@Transactional(readOnly = true)
	List<SessionCard> draw(Set<DeckKey> chosenDecks, Set<CardStatus> chosenStatuses, SessionDirection direction,
			int count) {
		chosenDecks.forEach(deck -> decks.getDeck(deck.domainSlug(), deck.deckId()));
		List<CardWithStatus> candidates = cardsOf(chosenDecks).stream()
			.filter(card -> chosenStatuses.contains(card.status()))
			.toList();
		RandomGenerator random = ThreadLocalRandom.current();
		return SessionDraw.draw(candidates, CardWithStatus::status, count, random)
			.stream()
			.map(drawn -> new SessionCard(drawn.card(), drawn.status(),
					drawn.card().reversible() ? direction.pick(random) : Direction.FORWARD))
			.toList();
	}

	/** Records an answer; it becomes the card's status. */
	@Transactional
	void answer(UUID cardId, Direction direction, Answer answer, Integer durationMs) {
		ReviewableCard card = cards.findReviewable(cardId)
			.filter(found -> direction == Direction.FORWARD || found.reversible())
			.orElseThrow(() -> noSuchCard(cardId));
		Instant now = clock.instant();
		log.save(new ReviewLogEntry(currentUser.id(), card.id(), direction, answer, now, durationMs));
		states.save(UUID.randomUUID(), currentUser.id(), card.id(), answer.status().name(), now);
		events.publishEvent(new CardReviewed(currentUser.id(), card.id(), now, durationMs));
	}

	/**
	 * Sets a card aside, or brings it back among the known ones. Idempotent. It is not an answer, so
	 * nothing is logged; bringing back a card that is not mastered leaves its status as it is.
	 */
	@Transactional
	void setMastered(UUID cardId, boolean mastered) {
		ReviewableCard card = cards.findReviewable(cardId).orElseThrow(() -> noSuchCard(cardId));
		if (mastered == (statusOf(card, statuses()) == CardStatus.MASTERED)) {
			return;
		}
		CardStatus status = mastered ? CardStatus.MASTERED : CardStatus.KNOWN;
		states.save(UUID.randomUUID(), currentUser.id(), card.id(), status.name(), clock.instant());
	}

	private List<CardWithStatus> cardsOf(Set<DeckKey> chosenDecks) {
		Map<UUID, CardStatus> statuses = statuses();
		return cards.reviewableCards()
			.stream()
			.filter(card -> chosenDecks.contains(DeckKey.of(card)))
			.map(card -> new CardWithStatus(card, statusOf(card, statuses)))
			.toList();
	}

	private Map<UUID, CardStatus> statuses() {
		return states.findByUserId(currentUser.id())
			.stream()
			.collect(Collectors.toMap(CardState::getCardId, CardState::getStatus));
	}

	private static CardStatus statusOf(ReviewableCard card, Map<UUID, CardStatus> statuses) {
		return statuses.getOrDefault(card.id(), CardStatus.NEW);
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

	private static ErrorResponseException noSuchCard(UUID cardId) {
		return new ErrorResponseException(HttpStatus.NOT_FOUND, ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,
				"No card to review with id '%s'.".formatted(cardId)), null);
	}

	/** A deck, by its domain and its id from the content files. */
	record DeckKey(String domainSlug, String deckId) {

		static DeckKey of(ReviewableCard card) {
			return new DeckKey(card.domainSlug(), card.deckId());
		}

	}

	/**
	 * @param started whether the learner has begun this deck's module, or already answered its cards
	 * @param counts how many cards have each status; a status without cards is absent
	 */
	record DeckOverview(DeckKey key, String domainName, String deckTitle, boolean started,
			Map<CardStatus, Integer> counts) {
	}

	record DeckCards(String domainName, String deckTitle, List<CardWithStatus> cards) {
	}

	record CardWithStatus(ReviewableCard card, CardStatus status) {
	}

	record SessionCard(ReviewableCard card, CardStatus status, Direction direction) {
	}

}
