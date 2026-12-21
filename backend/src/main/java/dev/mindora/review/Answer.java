package dev.mindora.review;

/** What the learner says after seeing the answer of a card. Their word decides the card's status. */
enum Answer {

	NOT_KNOWN, HARD, KNOWN, MASTERED;

	CardStatus status() {
		return switch (this) {
			case NOT_KNOWN -> CardStatus.NOT_KNOWN;
			case HARD -> CardStatus.HARD;
			case KNOWN -> CardStatus.KNOWN;
			case MASTERED -> CardStatus.MASTERED;
		};
	}

}
