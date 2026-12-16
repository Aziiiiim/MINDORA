package dev.mindora.review;

/** Which side of a card is shown first. */
public enum Direction {

	/** Front first: recognizing the answer, e.g. Indonesian to French. */
	FORWARD,

	/** Back first: producing the front, e.g. French to Indonesian. Only for decks reviewed both ways. */
	REVERSE

}
