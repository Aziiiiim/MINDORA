package dev.mindora.review.fsrs;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.DoubleSupplier;

/**
 * The FSRS-6 spaced-repetition scheduler: pure logic, with no framework or database dependency.
 * <p>
 * A port of the reference implementation, <a href="https://github.com/open-spaced-repetition/py-fsrs">py-fsrs</a>
 * v6.3.4, checked against its test values. One deliberate difference: the days elapsed since the
 * last review are counted in calendar days in the learner's time zone, as Anki does, rather than in
 * full 24-hour periods. A card due "tomorrow" can then be reviewed at any hour of that day.
 */
public final class FsrsScheduler {

	/** FSRS-6 default parameters, fitted by the FSRS authors on a large set of Anki review logs. */
	static final double[] DEFAULT_PARAMETERS = { 0.212, 1.2931, 2.3065, 8.2956, 6.4133, 0.8334, 3.0194, 0.001,
			1.8722, 0.1666, 0.796, 1.4835, 0.0614, 0.2629, 1.6483, 0.6014, 1.8729, 0.5425, 0.0912, 0.0658, 0.1542 };

	private static final double STABILITY_MIN = 0.001;

	private static final double MIN_DIFFICULTY = 1.0;

	private static final double MAX_DIFFICULTY = 10.0;

	private static final double DESIRED_RETENTION = 0.9;

	private static final int MAXIMUM_INTERVAL_DAYS = 36500;

	private static final List<Duration> LEARNING_STEPS = List.of(Duration.ofMinutes(1), Duration.ofMinutes(10));

	private static final List<Duration> RELEARNING_STEPS = List.of(Duration.ofMinutes(10));

	private final double[] w = DEFAULT_PARAMETERS;

	private final double decay = -w[20];

	private final double factor = Math.pow(0.9, 1 / decay) - 1;

	private final ZoneId zone;

	/** Source of randomness for interval fuzz, or {@code null} for exact intervals. */
	private final DoubleSupplier fuzz;

	private FsrsScheduler(ZoneId zone, DoubleSupplier fuzz) {
		this.zone = zone;
		this.fuzz = fuzz;
	}

	/**
	 * A scheduler that spreads review intervals of 3 days or more by a few percent, so that cards
	 * learned together do not keep coming back on the same day.
	 */
	public static FsrsScheduler withFuzz(ZoneId zone, DoubleSupplier random) {
		return new FsrsScheduler(zone, random);
	}

	/** A scheduler with exact intervals, e.g. to preview what each rating would do. */
	public static FsrsScheduler withoutFuzz(ZoneId zone) {
		return new FsrsScheduler(zone, null);
	}

	/**
	 * Reviews a card.
	 * @param card the card's state, or {@code null} for a card never reviewed
	 * @param rating how well the card was recalled
	 * @param now when the review happens
	 * @return the card's new state
	 */
	public CardMemory review(CardMemory card, Rating rating, Instant now) {
		if (card == null) {
			double stability = initialStability(rating);
			double difficulty = clampDifficulty(initialDifficulty(rating));
			return afterStep(Phase.LEARNING, LEARNING_STEPS, 0, rating, stability, difficulty, now);
		}

		long elapsedDays = Math.max(0, ChronoUnit.DAYS.between(localDate(card.lastReview()), localDate(now)));
		double stability = (elapsedDays < 1) ? shortTermStability(card.stability(), rating)
				: nextStability(card.difficulty(), card.stability(), retrievability(elapsedDays, card.stability()),
						rating);
		double difficulty = nextDifficulty(card.difficulty(), rating);

		return switch (card.phase()) {
			case LEARNING -> afterStep(Phase.LEARNING, LEARNING_STEPS, card.step(), rating, stability, difficulty, now);
			case RELEARNING ->
				afterStep(Phase.RELEARNING, RELEARNING_STEPS, card.step(), rating, stability, difficulty, now);
			case REVIEW -> (rating == Rating.AGAIN && !RELEARNING_STEPS.isEmpty())
					? new CardMemory(Phase.RELEARNING, 0, stability, difficulty, now, now.plus(RELEARNING_STEPS.get(0)))
					: graduate(stability, difficulty, now);
		};
	}

	/** Moves a learning or relearning card through its steps, or into the review phase. */
	private CardMemory afterStep(Phase phase, List<Duration> steps, int step, Rating rating, double stability,
			double difficulty, Instant now) {
		if (steps.isEmpty() || (step >= steps.size() && rating != Rating.AGAIN)) {
			return graduate(stability, difficulty, now);
		}
		return switch (rating) {
			case AGAIN -> new CardMemory(phase, 0, stability, difficulty, now, now.plus(steps.get(0)));
			case HARD -> {
				Duration wait;
				if (step == 0 && steps.size() == 1) {
					wait = Duration.ofMillis(Math.round(steps.get(0).toMillis() * 1.5));
				}
				else if (step == 0) {
					wait = steps.get(0).plus(steps.get(1)).dividedBy(2);
				}
				else {
					wait = steps.get(step);
				}
				yield new CardMemory(phase, step, stability, difficulty, now, now.plus(wait));
			}
			case GOOD -> (step + 1 == steps.size()) ? graduate(stability, difficulty, now)
					: new CardMemory(phase, step + 1, stability, difficulty, now, now.plus(steps.get(step + 1)));
			case EASY -> graduate(stability, difficulty, now);
		};
	}

	private CardMemory graduate(double stability, double difficulty, Instant now) {
		int days = nextIntervalDays(stability);
		if (fuzz != null) {
			days = fuzzed(days);
		}
		return new CardMemory(Phase.REVIEW, null, stability, difficulty, now, now.plus(Duration.ofDays(days)));
	}

	private double retrievability(long elapsedDays, double stability) {
		return Math.pow(1 + factor * elapsedDays / stability, decay);
	}

	private int nextIntervalDays(double stability) {
		double interval = stability / factor * (Math.pow(DESIRED_RETENTION, 1 / decay) - 1);
		// Math.rint rounds half to even, like Python's round() in the reference implementation.
		long days = (long) Math.rint(interval);
		return (int) Math.min(Math.max(days, 1), MAXIMUM_INTERVAL_DAYS);
	}

	private double initialStability(Rating rating) {
		return Math.max(w[rating.grade() - 1], STABILITY_MIN);
	}

	private double initialDifficulty(Rating rating) {
		return w[4] - Math.exp(w[5] * (rating.grade() - 1)) + 1;
	}

	private double shortTermStability(double stability, Rating rating) {
		double increase = Math.exp(w[17] * (rating.grade() - 3 + w[18])) * Math.pow(stability, -w[19]);
		if (rating != Rating.AGAIN) {
			increase = Math.max(increase, 1.0);
		}
		return Math.max(stability * increase, STABILITY_MIN);
	}

	private double nextDifficulty(double difficulty, Rating rating) {
		double delta = -(w[6] * (rating.grade() - 3));
		double damped = difficulty + (10.0 - difficulty) * delta / 9.0;
		double meanReverted = w[7] * initialDifficulty(Rating.EASY) + (1 - w[7]) * damped;
		return clampDifficulty(meanReverted);
	}

	private static double clampDifficulty(double difficulty) {
		return Math.min(Math.max(difficulty, MIN_DIFFICULTY), MAX_DIFFICULTY);
	}

	private double nextStability(double difficulty, double stability, double retrievability, Rating rating) {
		double next = (rating == Rating.AGAIN) ? forgetStability(difficulty, stability, retrievability)
				: recallStability(difficulty, stability, retrievability, rating);
		return Math.max(next, STABILITY_MIN);
	}

	private double forgetStability(double difficulty, double stability, double retrievability) {
		double longTerm = w[11] * Math.pow(difficulty, -w[12]) * (Math.pow(stability + 1, w[13]) - 1)
				* Math.exp((1 - retrievability) * w[14]);
		double shortTerm = stability / Math.exp(w[17] * w[18]);
		return Math.min(longTerm, shortTerm);
	}

	private double recallStability(double difficulty, double stability, double retrievability, Rating rating) {
		double hardPenalty = (rating == Rating.HARD) ? w[15] : 1;
		double easyBonus = (rating == Rating.EASY) ? w[16] : 1;
		return stability * (1 + Math.exp(w[8]) * (11 - difficulty) * Math.pow(stability, -w[9])
				* (Math.exp((1 - retrievability) * w[10]) - 1) * hardPenalty * easyBonus);
	}

	private int fuzzed(int days) {
		if (days < 2.5) {
			return days;
		}
		double delta = 1.0 + 0.15 * Math.max(Math.min(days, 7.0) - 2.5, 0.0)
				+ 0.1 * Math.max(Math.min(days, 20.0) - 7.0, 0.0) + 0.05 * Math.max(days - 20.0, 0.0);
		int min = (int) Math.rint(days - delta);
		int max = (int) Math.rint(days + delta);
		min = Math.max(2, min);
		max = Math.min(max, MAXIMUM_INTERVAL_DAYS);
		min = Math.min(min, max);
		int fuzzedDays = (int) Math.floor(fuzz.getAsDouble() * (max - min + 1)) + min;
		return Math.min(fuzzedDays, MAXIMUM_INTERVAL_DAYS);
	}

	private LocalDate localDate(Instant instant) {
		return instant.atZone(zone).toLocalDate();
	}

}
