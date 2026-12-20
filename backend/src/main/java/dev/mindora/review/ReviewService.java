package dev.mindora.review;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.ErrorResponseException;

import dev.mindora.catalog.CardCatalog;
import dev.mindora.catalog.CardCatalog.ReviewableCard;
import dev.mindora.identity.CurrentUser;
import dev.mindora.review.fsrs.CardMemory;
import dev.mindora.review.fsrs.FsrsScheduler;
import dev.mindora.review.fsrs.Phase;
import dev.mindora.review.fsrs.Rating;

/**
 * Builds review sessions and records answers.
 * <p>
 * A session shows, in this order: the cards that are due, then new cards (up to the daily limit), then
 * learning cards due within the next {@link #LEARN_AHEAD} so that a session can end instead of making
 * the learner wait a few minutes for them. Review cards, scheduled in days, are due all day long on
 * their due date; learning cards, scheduled in minutes, at their exact due time.
 */
@Service
class ReviewService {

	static final Duration LEARN_AHEAD = Duration.ofMinutes(20);

	private final CardStateRepository states;

	private final ReviewLogRepository log;

	private final CardCatalog catalog;

	private final CurrentUser currentUser;

	private final Clock clock;

	private final ReviewProperties properties;

	private final FsrsScheduler scheduler;

	private final FsrsScheduler previewScheduler;

	private final ApplicationEventPublisher events;

	ReviewService(CardStateRepository states, ReviewLogRepository log, CardCatalog catalog, CurrentUser currentUser,
			Clock clock, ReviewProperties properties, ApplicationEventPublisher events) {
		this.states = states;
		this.log = log;
		this.catalog = catalog;
		this.currentUser = currentUser;
		this.clock = clock;
		this.properties = properties;
		this.events = events;
		// A single user, so a single time zone: schedulers would become per user with authentication.
		this.scheduler = FsrsScheduler.withFuzz(currentUser.zone(), () -> ThreadLocalRandom.current().nextDouble());
		this.previewScheduler = FsrsScheduler.withoutFuzz(currentUser.zone());
	}

	@Transactional(readOnly = true)
	Session session() {
		return buildSession(clock.instant());
	}

	/** Records an answer and returns the session that follows. */
	@Transactional
	Session answer(UUID cardId, Direction direction, Rating rating, Integer durationMs) {
		Instant now = clock.instant();
		ReviewableCard card = catalog.findReviewable(cardId)
			.filter(found -> direction == Direction.FORWARD || found.reversible())
			.orElseThrow(() -> new ErrorResponseException(HttpStatus.NOT_FOUND, ProblemDetail
				.forStatusAndDetail(HttpStatus.NOT_FOUND, "No card to review with id '%s'.".formatted(cardId)), null));

		Optional<CardState> existing = states.findByUserIdAndCardIdAndDirection(currentUser.id(), card.id(),
				direction);
		CardMemory next = scheduler.review(existing.map(CardState::memory).orElse(null), rating, now);
		if (existing.isPresent()) {
			existing.get().apply(next);
		}
		else {
			states.save(new CardState(currentUser.id(), card.id(), direction, next));
		}
		log.save(new ReviewLogEntry(currentUser.id(), card.id(), direction, rating, now, durationMs));
		events.publishEvent(new CardReviewed(currentUser.id(), card.id(), now, durationMs));
		// Surfaces a concurrent answer to the same card now, as a conflict, rather than at commit.
		states.flush();

		return buildSession(now);
	}

	private Session buildSession(Instant now) {
		ZoneId zone = currentUser.zone();
		LocalDate today = LocalDate.ofInstant(now, zone);
		Instant startOfToday = today.atStartOfDay(zone).toInstant();
		Instant startOfTomorrow = today.plusDays(1).atStartOfDay(zone).toInstant();

		List<ReviewableCard> cards = catalog.reviewableCards();
		Map<UUID, ReviewableCard> cardsById = cards.stream()
			.collect(Collectors.toMap(ReviewableCard::id, Function.identity()));
		Map<UUID, Integer> catalogOrder = new HashMap<>();
		for (int i = 0; i < cards.size(); i++) {
			catalogOrder.put(cards.get(i).id(), i);
		}
		// Cards due at the same time come in the order of the learning path, so that sessions are predictable.
		Comparator<CardState> byDueThenPath = Comparator.comparing(CardState::getDueAt)
			.thenComparing(state -> catalogOrder.get(state.getCardId()))
			.thenComparing(CardState::getDirection);
		Map<Key, CardState> stateByKey = new HashMap<>();
		for (CardState state : states.findByUserId(currentUser.id())) {
			// States of cards removed from the content are kept, in case the cards come back, but not shown.
			if (cardsById.containsKey(state.getCardId())) {
				stateByKey.put(new Key(state.getCardId(), state.getDirection()), state);
			}
		}

		List<CardState> due = stateByKey.values()
			.stream()
			.filter(state -> isDue(state, now, startOfTomorrow))
			.sorted(byDueThenPath)
			.toList();

		// Captured cards are words the learner chose today: they are introduced at once, without using
		// up the daily allowance of new cards from the learning paths (ADR 0007).
		long introducedToday = stateByKey.values()
			.stream()
			.filter(state -> !state.getIntroducedAt().isBefore(startOfToday))
			.filter(state -> !cardsById.get(state.getCardId()).captured())
			.count();
		int newAllowed = (int) Math.max(0, properties.newCardsPerDay() - introducedToday);
		List<Key> candidates = newCards(cards, stateByKey, startOfToday);
		List<Key> newCards = new ArrayList<>();
		candidates.stream().filter(key -> cardsById.get(key.cardId()).captured()).forEach(newCards::add);
		candidates.stream()
			.filter(key -> !cardsById.get(key.cardId()).captured())
			.limit(newAllowed)
			.forEach(newCards::add);
		int newCount = newCards.size();

		ReviewItem next = null;
		if (!due.isEmpty()) {
			next = item(cardsById, due.get(0), now);
		}
		else if (newCount > 0) {
			Key key = newCards.get(0);
			next = new ReviewItem(cardsById.get(key.cardId()), key.direction(), true, preview(null, now));
		}
		else {
			Instant learnAheadLimit = now.plus(LEARN_AHEAD);
			next = stateByKey.values()
				.stream()
				.filter(state -> state.getPhase() != Phase.REVIEW && !state.getDueAt().isAfter(learnAheadLimit))
				.min(byDueThenPath)
				.map(state -> item(cardsById, state, now))
				.orElse(null);
		}

		Instant nextDueAt = (next != null) ? null
				: stateByKey.values().stream().map(CardState::getDueAt).min(Comparator.naturalOrder()).orElse(null);
		return new Session(next, due.size(), newCount, nextDueAt);
	}

	private static boolean isDue(CardState state, Instant now, Instant startOfTomorrow) {
		return (state.getPhase() == Phase.REVIEW) ? state.getDueAt().isBefore(startOfTomorrow)
				: !state.getDueAt().isAfter(now);
	}

	/**
	 * Cards never reviewed, in the order to introduce them. The reverse direction of a card comes only
	 * once its forward direction was introduced on an earlier day: recognizing a word comes before
	 * producing it, and seeing both sides on the same day would make the second one trivial.
	 */
	private static List<Key> newCards(List<ReviewableCard> cards, Map<Key, CardState> stateByKey,
			Instant startOfToday) {
		List<Key> result = new ArrayList<>();
		for (ReviewableCard card : cards) {
			CardState forward = stateByKey.get(new Key(card.id(), Direction.FORWARD));
			if (forward == null) {
				result.add(new Key(card.id(), Direction.FORWARD));
			}
			else if (card.reversible() && forward.getIntroducedAt().isBefore(startOfToday)
					&& !stateByKey.containsKey(new Key(card.id(), Direction.REVERSE))) {
				result.add(new Key(card.id(), Direction.REVERSE));
			}
		}
		return result;
	}

	private ReviewItem item(Map<UUID, ReviewableCard> cardsById, CardState state, Instant now) {
		return new ReviewItem(cardsById.get(state.getCardId()), state.getDirection(), false,
				preview(state.memory(), now));
	}

	/** How long until the card comes back, for each rating, without fuzz. */
	private Map<Rating, Duration> preview(CardMemory memory, Instant now) {
		Map<Rating, Duration> intervals = new EnumMap<>(Rating.class);
		for (Rating rating : Rating.values()) {
			intervals.put(rating, Duration.between(now, previewScheduler.review(memory, rating, now).due()));
		}
		return intervals;
	}

	private record Key(UUID cardId, Direction direction) {
	}

	/** The next card to review, if any, and what remains. {@code nextDueAt} is set when there is no card. */
	record Session(ReviewItem next, int dueCount, int newCount, Instant nextDueAt) {
	}

	record ReviewItem(ReviewableCard card, Direction direction, boolean isNew, Map<Rating, Duration> intervals) {
	}

}
