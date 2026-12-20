package dev.mindora.review;

import java.time.Instant;

import org.springframework.stereotype.Service;

import dev.mindora.review.ReviewService.Session;

/** What is waiting in review, as other modules see it. */
@Service
public class ReviewQueue {

	private final ReviewService reviews;

	ReviewQueue(ReviewService reviews) {
		this.reviews = reviews;
	}

	public Waiting waiting() {
		Session session = reviews.session();
		return new Waiting(session.dueCount(), session.newCount(), session.next() != null, session.nextDueAt());
	}

	/**
	 * @param dueCount cards due today, in every domain
	 * @param newCount new cards that can still be introduced today
	 * @param hasCardNow whether a session would show a card right now (it may be a learning card)
	 * @param nextDueAt when the next card is due, when there is nothing to review now
	 */
	public record Waiting(int dueCount, int newCount, boolean hasCardNow, Instant nextDueAt) {
	}

}
