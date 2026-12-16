package dev.mindora.review;

import java.time.Instant;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.mindora.review.ReviewService.ReviewItem;
import dev.mindora.review.ReviewService.Session;
import dev.mindora.review.fsrs.Rating;
import io.swagger.v3.oas.annotations.media.Schema;

@RestController
@RequestMapping(path = "/api/review", produces = MediaType.APPLICATION_JSON_VALUE)
class ReviewController {

	private final ReviewService service;

	ReviewController(ReviewService service) {
		this.service = service;
	}

	@GetMapping("/session")
	ReviewSessionResponse session() {
		return ReviewSessionResponse.from(service.session());
	}

	/** Records an answer and returns what comes next, saving a round trip on the phone. */
	@PostMapping(path = "/answers", consumes = MediaType.APPLICATION_JSON_VALUE)
	ReviewSessionResponse answer(@Valid @RequestBody AnswerRequest request) {
		return ReviewSessionResponse
			.from(service.answer(request.cardId(), request.direction(), request.rating(), request.durationMs()));
	}

	/** Two answers to the same card at the same time, e.g. a double tap or two open tabs. */
	@ExceptionHandler({ OptimisticLockingFailureException.class, DataIntegrityViolationException.class })
	ProblemDetail concurrentAnswer() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
				"This card was answered twice at the same time. The first answer was kept.");
	}

	/**
	 * @param durationMs how long the answer took, if known
	 */
	record AnswerRequest(@NotNull UUID cardId, @NotNull Direction direction, @NotNull Rating rating,
			@PositiveOrZero @Schema(types = { "integer", "null" }, format = "int32") Integer durationMs) {
	}

	/**
	 * @param card the next card, or none when the session is over
	 * @param nextDueAt when the next card is due, when the session is over and some card is scheduled
	 */
	record ReviewSessionResponse(@Schema(types = { "object", "null" }) ReviewCardResponse card, int dueCount,
			int newCount, @Schema(types = { "string", "null" }, format = "date-time") Instant nextDueAt) {

		static ReviewSessionResponse from(Session session) {
			return new ReviewSessionResponse(
					(session.next() != null) ? ReviewCardResponse.from(session.next()) : null, session.dueCount(),
					session.newCount(), session.nextDueAt());
		}

	}

	/**
	 * A card to review. {@code prompt} is the side shown first: the front, or the back for a reverse
	 * review.
	 */
	record ReviewCardResponse(UUID cardId, Direction direction, String prompt, String answer,
			@Schema(types = { "string", "null" }) String note, boolean isNew, String domainName, String deckTitle,
			ReviewIntervalsResponse intervals) {

		static ReviewCardResponse from(ReviewItem item) {
			var card = item.card();
			boolean forward = item.direction() == Direction.FORWARD;
			var intervals = item.intervals();
			return new ReviewCardResponse(card.id(), item.direction(), forward ? card.front() : card.back(),
					forward ? card.back() : card.front(), card.note(), item.isNew(), card.domainName(),
					card.deckTitle(),
					new ReviewIntervalsResponse(intervals.get(Rating.AGAIN).toSeconds(),
							intervals.get(Rating.HARD).toSeconds(), intervals.get(Rating.GOOD).toSeconds(),
							intervals.get(Rating.EASY).toSeconds()));
		}

	}

	/** Seconds until the card comes back, for each possible answer. */
	record ReviewIntervalsResponse(long again, long hard, long good, long easy) {
	}

}
