package dev.mindora.review;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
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
import dev.mindora.identity.CurrentUser;
import dev.mindora.review.fsrs.Rating;

/**
 * Free practice (issue #15): a deck's cards, answered as often as the learner wants, outside their
 * schedule. Only cards already met in review are practised, in the directions already met. Answers
 * are logged in {@code practice_log} and never touch {@code card_state}: reviewing a card early would
 * move its due date and skew its FSRS memory model.
 */
@Service
class PracticeService {

	private final CardCatalog cards;

	private final DeckCatalog decks;

	private final CardStateRepository states;

	private final PracticeLogRepository log;

	private final CurrentUser currentUser;

	private final Clock clock;

	private final ApplicationEventPublisher events;

	PracticeService(CardCatalog cards, DeckCatalog decks, CardStateRepository states, PracticeLogRepository log,
			CurrentUser currentUser, Clock clock, ApplicationEventPublisher events) {
		this.cards = cards;
		this.decks = decks;
		this.states = states;
		this.log = log;
		this.currentUser = currentUser;
		this.clock = clock;
		this.events = events;
	}

	/** The decks that have cards to practise, in review order, with how many (card, direction) pairs. */
	@Transactional(readOnly = true)
	List<PracticeDeck> decks() {
		Set<Seen> seen = seen();
		Map<String, PracticeDeck> result = new LinkedHashMap<>();
		for (ReviewableCard card : cards.reviewableCards()) {
			int count = (seen.contains(new Seen(card.id(), Direction.FORWARD)) ? 1 : 0)
					+ (seen.contains(new Seen(card.id(), Direction.REVERSE)) ? 1 : 0);
			if (count > 0) {
				result.merge(card.domainSlug() + "/" + card.deckId(),
						new PracticeDeck(card.domainSlug(), card.domainName(), card.deckId(), card.deckTitle(), count),
						(a, b) -> new PracticeDeck(a.domainSlug(), a.domainName(), a.deckId(), a.deckTitle(),
								a.cardCount() + b.cardCount()));
			}
		}
		return List.copyOf(result.values());
	}

	/** A deck's cards to practise, in deck order; the client shuffles them. 404 for an unknown deck. */
	@Transactional(readOnly = true)
	List<PracticeCard> cards(String domainSlug, String deckId) {
		decks.getDeck(domainSlug, deckId);
		Set<Seen> seen = seen();
		List<PracticeCard> result = new ArrayList<>();
		for (ReviewableCard card : cards.reviewableCards()) {
			if (!card.domainSlug().equals(domainSlug) || !card.deckId().equals(deckId)) {
				continue;
			}
			for (Direction direction : Direction.values()) {
				if (seen.contains(new Seen(card.id(), direction))) {
					result.add(new PracticeCard(card, direction));
				}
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

	private Set<Seen> seen() {
		return states.findByUserId(currentUser.id())
			.stream()
			.map(state -> new Seen(state.getCardId(), state.getDirection()))
			.collect(Collectors.toSet());
	}

	private record Seen(UUID cardId, Direction direction) {
	}

	record PracticeDeck(String domainSlug, String domainName, String deckId, String deckTitle, int cardCount) {
	}

	record PracticeCard(ReviewableCard card, Direction direction) {
	}

}
