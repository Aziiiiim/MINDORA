package dev.mindora.review.fsrs;

/** How well a card was recalled. The numeric grade (1 to 4) is the one used by the FSRS formulas. */
public enum Rating {

	AGAIN(1), HARD(2), GOOD(3), EASY(4);

	private final int grade;

	Rating(int grade) {
		this.grade = grade;
	}

	int grade() {
		return grade;
	}

}
