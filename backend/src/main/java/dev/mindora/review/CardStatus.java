package dev.mindora.review;

/** Where the learner stands with a card, in their own judgment. One status per card, both ways. */
enum CardStatus {

	/** Never answered. Not stored: such a card has no {@link CardState}. */
	NEW,

	NOT_KNOWN,

	HARD,

	KNOWN,

	/** Never drawn again until the learner brings the card back. */
	MASTERED

}
