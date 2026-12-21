package dev.mindora.review;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import dev.mindora.review.ReviewService.CardWithStatus;
import dev.mindora.review.ReviewService.DeckCards;
import dev.mindora.review.ReviewService.DeckKey;
import dev.mindora.review.ReviewService.DeckOverview;
import dev.mindora.review.ReviewService.SessionCard;

@RestController
@RequestMapping(path = "/api/review", produces = MediaType.APPLICATION_JSON_VALUE)
class ReviewController {

	private final ReviewService service;

	ReviewController(ReviewService service) {
		this.service = service;
	}

	@GetMapping("/decks")
	List<ReviewDeckResponse> decks() {
		return service.decks().stream().map(ReviewDeckResponse::from).toList();
	}

	@GetMapping("/decks/{slug}/{deckId}")
	DeckCardsResponse deck(@PathVariable String slug, @PathVariable String deckId) {
		return DeckCardsResponse.from(service.deck(new DeckKey(slug, deckId)));
	}

	/**
	 * Draws cards at random: two calls give two different sessions.
	 * @param deck the decks to draw from, each as {@code <domain slug>/<deck id>}
	 * @param status the cards to draw from
	 * @param count how many cards at most; all of them when absent
	 */
	@GetMapping("/session")
	List<SessionCardResponse> session(@RequestParam List<String> deck, @RequestParam Set<CardStatus> status,
			@RequestParam SessionDirection direction, @RequestParam(required = false) @Positive Integer count) {
		Set<DeckKey> decks = deck.stream().map(ReviewController::parseDeck).collect(Collectors.toSet());
		return service.draw(decks, status, direction, (count != null) ? count : Integer.MAX_VALUE)
			.stream()
			.map(SessionCardResponse::from)
			.toList();
	}

	@PostMapping(path = "/answers", consumes = MediaType.APPLICATION_JSON_VALUE)
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void answer(@Valid @RequestBody AnswerRequest request) {
		service.answer(request.cardId(), request.direction(), request.answer(), request.durationMs());
	}

	/** Sets a card aside: it is not drawn any more. Idempotent. */
	@PutMapping("/cards/{cardId}/mastered")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void setAside(@PathVariable UUID cardId) {
		service.setMastered(cardId, true);
	}

	/** Brings a mastered card back among the known ones. Idempotent. */
	@DeleteMapping("/cards/{cardId}/mastered")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void bringBack(@PathVariable UUID cardId) {
		service.setMastered(cardId, false);
	}

	private static DeckKey parseDeck(String value) {
		String[] parts = value.split("/", -1);
		if (parts.length != 2) {
			throw new ErrorResponseException(HttpStatus.BAD_REQUEST, ProblemDetail.forStatusAndDetail(
					HttpStatus.BAD_REQUEST, "'%s' is not a deck: expected '<domain>/<deck>'.".formatted(value)), null);
		}
		return new DeckKey(parts[0], parts[1]);
	}

	/** @param durationMs how long the answer took, if known */
	record AnswerRequest(@NotNull UUID cardId, @NotNull Direction direction, @NotNull Answer answer,
			@PositiveOrZero @Schema(types = { "integer", "null" }, format = "int32") Integer durationMs) {
	}

	/** @param started whether the learner has begun this deck's module, or already answered its cards */
	record ReviewDeckResponse(String domainSlug, String domainName, String deckId, String deckTitle, boolean started,
			CountsResponse counts) {

		static ReviewDeckResponse from(DeckOverview deck) {
			return new ReviewDeckResponse(deck.key().domainSlug(), deck.domainName(), deck.key().deckId(),
					deck.deckTitle(), deck.started(), CountsResponse.from(deck.counts()));
		}

	}

	/** How many cards have each status; {@code unseen} are the new ones. */
	record CountsResponse(int unseen, int notKnown, int hard, int known, int mastered) {

		static CountsResponse from(Map<CardStatus, Integer> counts) {
			return new CountsResponse(counts.getOrDefault(CardStatus.NEW, 0),
					counts.getOrDefault(CardStatus.NOT_KNOWN, 0), counts.getOrDefault(CardStatus.HARD, 0),
					counts.getOrDefault(CardStatus.KNOWN, 0), counts.getOrDefault(CardStatus.MASTERED, 0));
		}

	}

	record DeckCardsResponse(String domainName, String deckTitle, List<DeckCardResponse> cards) {

		static DeckCardsResponse from(DeckCards deck) {
			return new DeckCardsResponse(deck.domainName(), deck.deckTitle(),
					deck.cards().stream().map(DeckCardResponse::from).toList());
		}

	}

	record DeckCardResponse(UUID cardId, String front, String back,
			@Schema(types = { "string", "null" }) String note, CardStatus status) {

		static DeckCardResponse from(CardWithStatus item) {
			var card = item.card();
			return new DeckCardResponse(card.id(), card.front(), card.back(), card.note(), item.status());
		}

	}

	/** {@code prompt} is the side shown first: the front, or the back the other way round. */
	record SessionCardResponse(UUID cardId, Direction direction, String prompt, String answer,
			@Schema(types = { "string", "null" }) String note, CardStatus status, String domainName,
			String deckTitle) {

		static SessionCardResponse from(SessionCard item) {
			var card = item.card();
			boolean forward = item.direction() == Direction.FORWARD;
			return new SessionCardResponse(card.id(), item.direction(), forward ? card.front() : card.back(),
					forward ? card.back() : card.front(), card.note(), item.status(), card.domainName(),
					card.deckTitle());
		}

	}

}
