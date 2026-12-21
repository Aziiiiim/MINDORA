package dev.mindora.review;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class SessionDrawTests {

	private final Random random = new Random(42);

	@Test
	void drawsEveryCardOnceWhenAskedForAll() {
		List<Integer> cards = IntStream.range(0, 30).boxed().toList();

		List<Integer> drawn = SessionDraw.draw(cards, card -> CardStatus.NEW, Integer.MAX_VALUE, random);

		assertThat(drawn).containsExactlyInAnyOrderElementsOf(cards).isNotEqualTo(cards);
	}

	@Test
	void canStartWithAnyCardOfTheDeck() {
		List<Integer> cards = IntStream.range(0, 10).boxed().toList();
		Set<Integer> firstCards = new HashSet<>();

		for (int i = 0; i < 500; i++) {
			firstCards.addAll(SessionDraw.draw(cards, card -> CardStatus.NEW, 1, random));
		}

		assertThat(firstCards).containsExactlyInAnyOrderElementsOf(cards);
	}

	@Test
	void favoursTheCardsTheLearnerFindsDifficult() {
		List<CardStatus> cards = List.of(CardStatus.KNOWN, CardStatus.NEW, CardStatus.HARD, CardStatus.NOT_KNOWN);
		int[] draws = new int[CardStatus.values().length];

		for (int i = 0; i < 10_000; i++) {
			draws[SessionDraw.draw(cards, Function.identity(), 1, random).getFirst().ordinal()]++;
		}

		assertThat(draws[CardStatus.NOT_KNOWN.ordinal()]).isGreaterThan(draws[CardStatus.HARD.ordinal()]);
		assertThat(draws[CardStatus.HARD.ordinal()]).isGreaterThan(draws[CardStatus.NEW.ordinal()]);
		assertThat(draws[CardStatus.NEW.ordinal()]).isGreaterThan(draws[CardStatus.KNOWN.ordinal()]);
		assertThat(draws[CardStatus.KNOWN.ordinal()]).isPositive();
	}

}
