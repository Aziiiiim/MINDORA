package dev.mindora.review.fsrs;

import static dev.mindora.review.fsrs.Rating.AGAIN;
import static dev.mindora.review.fsrs.Rating.EASY;
import static dev.mindora.review.fsrs.Rating.GOOD;
import static dev.mindora.review.fsrs.Rating.HARD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Expected values come from the tests of the reference implementation, py-fsrs v6.3.4
 * ({@code tests/test_basic.py}), unless stated otherwise.
 */
class FsrsSchedulerTests {

	private static final Instant START = Instant.parse("2022-11-29T12:30:00Z");

	private final FsrsScheduler scheduler = FsrsScheduler.withoutFuzz(ZoneOffset.UTC);

	/** py-fsrs: test_review_card. */
	@Test
	void schedulesTheReferenceSequenceOfIntervals() {
		List<Rating> ratings = List.of(GOOD, GOOD, GOOD, GOOD, GOOD, GOOD, AGAIN, AGAIN, GOOD, GOOD, GOOD, GOOD, GOOD);

		List<Long> intervals = new ArrayList<>();
		CardMemory card = null;
		Instant now = START;
		for (Rating rating : ratings) {
			card = scheduler.review(card, rating, now);
			intervals.add(Duration.between(card.lastReview(), card.due()).toDays());
			now = card.due();
		}

		assertThat(intervals).containsExactly(0L, 2L, 11L, 46L, 163L, 498L, 0L, 0L, 2L, 4L, 7L, 12L, 21L);
	}

	/** py-fsrs: test_memo_state. */
	@Test
	void computesTheReferenceMemoryState() {
		List<Rating> ratings = List.of(AGAIN, GOOD, GOOD, GOOD, GOOD, GOOD);
		List<Integer> daysBefore = List.of(0, 0, 1, 3, 8, 21);

		CardMemory card = null;
		Instant now = START;
		for (int i = 0; i < ratings.size(); i++) {
			now = now.plus(Duration.ofDays(daysBefore.get(i)));
			card = scheduler.review(card, ratings.get(i), now);
		}

		assertThat(card.stability()).isCloseTo(53.62691, within(1e-4));
		assertThat(card.difficulty()).isCloseTo(6.3574867, within(1e-4));
	}

	/** py-fsrs: test_repeated_correct_reviews. */
	@Test
	void difficultyNeverFallsBelowOne() {
		CardMemory card = null;
		for (int i = 0; i < 10; i++) {
			card = scheduler.review(card, EASY, START.plusNanos(i * 1000L));
		}

		assertThat(card.difficulty()).isEqualTo(1.0);
	}

	/** py-fsrs: test_good_learning_steps, test_again_learning_steps, test_hard_learning_steps, test_easy_learning_steps. */
	@Test
	void movesNewCardsThroughTheLearningSteps() {
		CardMemory good = scheduler.review(null, GOOD, START);
		assertThat(good.phase()).isEqualTo(Phase.LEARNING);
		assertThat(good.step()).isEqualTo(1);
		assertThat(good.due()).isEqualTo(START.plus(Duration.ofMinutes(10)));

		CardMemory again = scheduler.review(null, AGAIN, START);
		assertThat(again.phase()).isEqualTo(Phase.LEARNING);
		assertThat(again.step()).isZero();
		assertThat(again.due()).isEqualTo(START.plus(Duration.ofMinutes(1)));

		CardMemory hard = scheduler.review(null, HARD, START);
		assertThat(hard.step()).isZero();
		assertThat(hard.due()).isEqualTo(START.plus(Duration.ofSeconds(330)));

		CardMemory easy = scheduler.review(null, EASY, START);
		assertThat(easy.phase()).isEqualTo(Phase.REVIEW);
		assertThat(easy.step()).isNull();
		assertThat(Duration.between(START, easy.due()).toDays()).isGreaterThanOrEqualTo(1);

		CardMemory graduated = scheduler.review(good, GOOD, good.due());
		assertThat(graduated.phase()).isEqualTo(Phase.REVIEW);
		assertThat(Duration.between(START, graduated.due()).toHours()).isGreaterThanOrEqualTo(24);
	}

	/** py-fsrs: test_learning_card_rate_hard_second_learning_step. */
	@Test
	void hardOnTheSecondLearningStepRepeatsThatStep() {
		CardMemory card = scheduler.review(null, GOOD, START);

		CardMemory hard = scheduler.review(card, HARD, card.due());

		assertThat(hard.step()).isEqualTo(1);
		assertThat(hard.due()).isEqualTo(card.due().plus(Duration.ofMinutes(10)));
	}

	/** py-fsrs: test_relearning. */
	@Test
	void sendsForgottenCardsBackThroughRelearning() {
		CardMemory card = scheduler.review(null, GOOD, START);
		card = scheduler.review(card, GOOD, card.due());
		card = scheduler.review(card, GOOD, card.due());

		card = scheduler.review(card, AGAIN, card.due());
		assertThat(card.phase()).isEqualTo(Phase.RELEARNING);
		assertThat(card.step()).isZero();
		assertThat(Duration.between(card.lastReview(), card.due())).isEqualTo(Duration.ofMinutes(10));

		card = scheduler.review(card, AGAIN, card.due());
		assertThat(card.phase()).isEqualTo(Phase.RELEARNING);
		assertThat(Duration.between(card.lastReview(), card.due())).isEqualTo(Duration.ofMinutes(10));

		card = scheduler.review(card, GOOD, card.due());
		assertThat(card.phase()).isEqualTo(Phase.REVIEW);
		assertThat(card.step()).isNull();
		assertThat(Duration.between(card.lastReview(), card.due()).toHours()).isGreaterThanOrEqualTo(24);
	}

	/** py-fsrs: test_stability_lower_bound. */
	@Test
	void stabilityStaysPositiveWhateverHappens() {
		CardMemory card = null;
		Instant now = START;
		for (int i = 0; i < 1000; i++) {
			card = scheduler.review(card, AGAIN, now);
			assertThat(card.stability()).isGreaterThanOrEqualTo(0.001);
			now = card.due().plus(Duration.ofDays(1));
		}
	}

	/** py-fsrs: test_same_day_hard_review_does_not_decrease_stability. */
	@Test
	void aSameDayHardReviewDoesNotDecreaseStability() {
		CardMemory card = scheduler.review(null, GOOD, START);

		CardMemory hard = scheduler.review(card, HARD, START.plus(Duration.ofMinutes(1)));

		assertThat(hard.stability()).isGreaterThanOrEqualTo(card.stability());
	}

	/** Mindora: elapsed days are calendar days in the learner's time zone. */
	@Test
	void countsElapsedDaysInTheLearnersTimeZone() {
		ZoneId jakarta = ZoneId.of("Asia/Jakarta");
		Instant beforeMidnight = Instant.parse("2026-01-01T16:50:00Z"); // 23:50 in Jakarta
		Instant afterMidnight = beforeMidnight.plus(Duration.ofMinutes(20)); // 00:10 the next day

		FsrsScheduler inJakarta = FsrsScheduler.withoutFuzz(jakarta);
		CardMemory card = inJakarta.review(null, EASY, beforeMidnight);
		CardMemory nextDay = inJakarta.review(card, GOOD, afterMidnight);
		CardMemory sameDay = scheduler.review(card, GOOD, afterMidnight); // same day in UTC

		assertThat(nextDay.stability()).isNotEqualTo(sameDay.stability());
	}

	/** Mindora: fuzz stays within the reference fuzz range, from its lower to its upper end. */
	@Test
	void spreadsLongIntervalsWithinTheFuzzRange() {
		CardMemory card = scheduler.review(null, EASY, START);
		card = scheduler.review(card, GOOD, card.due());
		CardMemory exactNext = scheduler.review(card, GOOD, card.due());
		long exact = Duration.between(exactNext.lastReview(), exactNext.due()).toDays();

		long lowest = intervalWithRandom(card, 0.0);
		long highest = intervalWithRandom(card, 0.999_999);

		// With an exact interval of 'exact' days, the reference range is exact ± delta, delta = 1 + 0.15 * 4.5
		// + 0.1 * (min(exact, 20) - 7) + 0.05 * max(exact - 20, 0).
		double delta = 1 + 0.15 * 4.5 + 0.1 * (Math.min(exact, 20) - 7) + 0.05 * Math.max(exact - 20, 0);
		assertThat(exact).as("the interval is long enough to be fuzzed").isGreaterThan(7);
		assertThat(lowest).isEqualTo(Math.round(exact - delta));
		assertThat(highest).isEqualTo(Math.round(exact + delta));
	}

	private static long intervalWithRandom(CardMemory card, double random) {
		CardMemory next = FsrsScheduler.withFuzz(ZoneOffset.UTC, () -> random).review(card, GOOD, card.due());
		return Duration.between(next.lastReview(), next.due()).toDays();
	}

}
