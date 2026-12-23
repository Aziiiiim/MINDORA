package dev.mindora.review;

import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.mindora.catalog.CardCatalog.ReviewableCard;
import dev.mindora.review.ReviewService.ReviewDeck;

@RestController
@RequestMapping(path = "/api/review", produces = MediaType.APPLICATION_JSON_VALUE)
class ReviewController {

	private final ReviewService service;

	ReviewController(ReviewService service) {
		this.service = service;
	}

	/**
	 * Every deck with all its cards, in one response: the learner picks cards among several decks,
	 * and a session runs in the browser on the cards picked.
	 */
	@GetMapping("/decks")
	List<ReviewDeckResponse> decks() {
		return service.decks().stream().map(ReviewDeckResponse::from).toList();
	}

	/**
	 * @param reversible whether its cards can also be shown back first
	 * @param started whether the learner has begun this deck's module
	 */
	record ReviewDeckResponse(String domainSlug, String domainName, String deckId, String deckTitle,
			boolean reversible, boolean started, List<ReviewCardResponse> cards) {

		static ReviewDeckResponse from(ReviewDeck deck) {
			return new ReviewDeckResponse(deck.key().domainSlug(), deck.domainName(), deck.key().deckId(),
					deck.deckTitle(), deck.reversible(), deck.started(),
					deck.cards().stream().map(ReviewCardResponse::from).toList());
		}

	}

	record ReviewCardResponse(UUID cardId, String front, String back,
			@Schema(types = { "string", "null" }) String note) {

		static ReviewCardResponse from(ReviewableCard card) {
			return new ReviewCardResponse(card.id(), card.front(), card.back(), card.note());
		}

	}

}
