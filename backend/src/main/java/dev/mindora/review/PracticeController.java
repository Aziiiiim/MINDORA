package dev.mindora.review;

import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import dev.mindora.review.PracticeService.PracticeCard;
import dev.mindora.review.PracticeService.PracticeDeck;
import dev.mindora.review.fsrs.Rating;

/** Free practice: never changes when cards are due (see {@link PracticeService}). */
@RestController
@RequestMapping(path = "/api/practice", produces = MediaType.APPLICATION_JSON_VALUE)
class PracticeController {

	private final PracticeService service;

	PracticeController(PracticeService service) {
		this.service = service;
	}

	@GetMapping("/decks")
	List<PracticeDeckResponse> decks() {
		return service.decks().stream().map(PracticeDeckResponse::from).toList();
	}

	@GetMapping("/decks/{slug}/{deckId}/cards")
	List<PracticeCardResponse> cards(@PathVariable String slug, @PathVariable String deckId) {
		return service.cards(slug, deckId).stream().map(PracticeCardResponse::from).toList();
	}

	@PostMapping(path = "/answers", consumes = MediaType.APPLICATION_JSON_VALUE)
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void answer(@Valid @RequestBody PracticeAnswerRequest request) {
		service.answer(request.cardId(), request.direction(), request.rating(), request.durationMs());
	}

	/** @param cardCount how many cards (counted per direction) can be practised */
	record PracticeDeckResponse(String domainSlug, String domainName, String deckId, String deckTitle,
			int cardCount) {

		static PracticeDeckResponse from(PracticeDeck deck) {
			return new PracticeDeckResponse(deck.domainSlug(), deck.domainName(), deck.deckId(), deck.deckTitle(),
					deck.cardCount());
		}

	}

	/** {@code prompt} is the side shown first: the front, or the back the other way round. */
	record PracticeCardResponse(UUID cardId, Direction direction, String prompt, String answer,
			@Schema(types = { "string", "null" }) String note) {

		static PracticeCardResponse from(PracticeCard practice) {
			var card = practice.card();
			boolean forward = practice.direction() == Direction.FORWARD;
			return new PracticeCardResponse(card.id(), practice.direction(), forward ? card.front() : card.back(),
					forward ? card.back() : card.front(), card.note());
		}

	}

	record PracticeAnswerRequest(@NotNull UUID cardId, @NotNull Direction direction, @NotNull Rating rating,
			@PositiveOrZero @Schema(types = { "integer", "null" }, format = "int32") Integer durationMs) {
	}

}
