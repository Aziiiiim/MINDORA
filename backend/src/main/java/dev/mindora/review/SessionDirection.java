package dev.mindora.review;

import java.util.random.RandomGenerator;

/** Which side of the cards a session shows first. */
enum SessionDirection {

	FORWARD, REVERSE,

	/** One side or the other, at random for each card. */
	BOTH;

	Direction pick(RandomGenerator random) {
		return switch (this) {
			case FORWARD -> Direction.FORWARD;
			case REVERSE -> Direction.REVERSE;
			case BOTH -> random.nextBoolean() ? Direction.FORWARD : Direction.REVERSE;
		};
	}

}
