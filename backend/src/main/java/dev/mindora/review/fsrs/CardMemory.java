package dev.mindora.review.fsrs;

import java.time.Instant;

/**
 * The scheduling state of a card after a review.
 *
 * @param phase the card's phase
 * @param step the current learning or relearning step, or {@code null} in the review phase
 * @param stability days for the probability of recall to fall from 100% to 90%
 * @param difficulty between 1 (easiest) and 10 (hardest)
 * @param lastReview when the card was last reviewed
 * @param due when the card should be reviewed next
 */
public record CardMemory(Phase phase, Integer step, double stability, double difficulty, Instant lastReview,
		Instant due) {

}
