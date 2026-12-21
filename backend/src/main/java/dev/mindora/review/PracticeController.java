package dev.mindora.review;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import dev.mindora.review.PracticeService.DeckKey;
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

	/** @param deck the decks to practise together, each as {@code <domain slug>/<deck id>} */
	@GetMapping("/cards")
	List<PracticeCardResponse> cards(@RequestParam List<String> deck) {
		Set<DeckKey> decks = deck.stream().map(PracticeController::parseDeck).collect(Collectors.toSet());
		return service.cards(decks).stream().map(PracticeCardResponse::from).toList();
	}

	private static DeckKey parseDeck(String value) {
		String[] parts = value.split("/", -1);
		if (parts.length != 2) {
			throw new ErrorResponseException(HttpStatus.BAD_REQUEST, ProblemDetail.forStatusAndDetail(
					HttpStatus.BAD_REQUEST, "'%s' is not a deck: expected '<domain>/<deck>'.".formatted(value)), null);
		}
		return new DeckKey(parts[0], parts[1]);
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
			@Schema(types = { "string", "null" }) String note, String domainName, String deckTitle) {

		static PracticeCardResponse from(PracticeCard practice) {
			var card = practice.card();
			boolean forward = practice.direction() == Direction.FORWARD;
			return new PracticeCardResponse(card.id(), practice.direction(), forward ? card.front() : card.back(),
					forward ? card.back() : card.front(), card.note(), card.domainName(), card.deckTitle());
		}

	}

	record PracticeAnswerRequest(@NotNull UUID cardId, @NotNull Direction direction, @NotNull Rating rating,
			@PositiveOrZero @Schema(types = { "integer", "null" }, format = "int32") Integer durationMs) {
	}

}
