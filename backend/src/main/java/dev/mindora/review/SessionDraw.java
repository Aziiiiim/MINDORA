package dev.mindora.review;

import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.random.RandomGenerator;

/**
 * Draws the cards of a session at random, never in deck order. Cards the learner finds difficult are
 * more likely to be drawn, so that repeating short sessions works on the weak points first.
 */
final class SessionDraw {

	private SessionDraw() {
	}

	/** Up to {@code count} items, without duplicates, in random order. */
	static <T> List<T> draw(List<T> items, Function<T, CardStatus> status, int count, RandomGenerator random) {
		// Weighted sampling without replacement (Efraimidis and Spirakis): the largest u^(1/weight) win.
		return items.stream()
			.map(item -> new Ticket<>(item, Math.pow(random.nextDouble(), 1.0 / weight(status.apply(item)))))
			.sorted(Comparator.comparingDouble((Ticket<T> ticket) -> ticket.score()).reversed())
			.limit(count)
			.map(Ticket::item)
			.toList();
	}

	private static int weight(CardStatus status) {
		return switch (status) {
			case NOT_KNOWN -> 4;
			case HARD -> 3;
			case NEW -> 2;
			case KNOWN, MASTERED -> 1;
		};
	}

	private record Ticket<T>(T item, double score) {
	}

}
