package dev.mindora.review;

import java.util.List;

import org.springframework.stereotype.Service;

import dev.mindora.review.ReviewService.DeckOverview;

/** Where the learner stands with their cards, as other modules see it. */
@Service
public class ReviewOverview {

	private final ReviewService reviews;

	ReviewOverview(ReviewService reviews) {
		this.reviews = reviews;
	}

	/** Counts the cards of the decks the learner has started, by status. */
	public StatusCounts startedDecks() {
		List<DeckOverview> started = reviews.decks().stream().filter(DeckOverview::started).toList();
		return new StatusCounts(count(started, CardStatus.NEW), count(started, CardStatus.NOT_KNOWN),
				count(started, CardStatus.HARD), count(started, CardStatus.KNOWN), count(started, CardStatus.MASTERED));
	}

	private static int count(List<DeckOverview> decks, CardStatus status) {
		return decks.stream().mapToInt(deck -> deck.counts().getOrDefault(status, 0)).sum();
	}

	public record StatusCounts(int unseen, int notKnown, int hard, int known, int mastered) {
	}

}
