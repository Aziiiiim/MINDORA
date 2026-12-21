package dev.mindora.activity;

enum ActivityType {

	CARD_REVIEWED,

	/** Past events only: free practice is part of review since ADR 0009. */
	CARD_PRACTISED,

	LESSON_COMPLETED, DECK_COMPLETED

}
