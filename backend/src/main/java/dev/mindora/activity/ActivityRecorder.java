package dev.mindora.activity;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import dev.mindora.progress.DeckCompleted;
import dev.mindora.progress.LessonCompleted;
import dev.mindora.review.CardPractised;
import dev.mindora.review.CardReviewed;

/**
 * Turns the other modules' events into activity. Listeners run synchronously, inside the
 * transaction that published the event: an action and its activity are committed or rolled back
 * together, with no event registry to run. Fine while recording is a single insert; an
 * asynchronous listener with Spring Modulith's event publication registry would be the next step if
 * listeners ever became slow or could fail on their own.
 */
@Component
class ActivityRecorder {

	private final ActivityEventRepository events;

	ActivityRecorder(ActivityEventRepository events) {
		this.events = events;
	}

	@EventListener
	void on(CardReviewed event) {
		events.save(new ActivityEvent(event.userId(), ActivityType.CARD_REVIEWED, event.cardId(), event.reviewedAt(),
				event.durationMs()));
	}

	@EventListener
	void on(CardPractised event) {
		events.save(new ActivityEvent(event.userId(), ActivityType.CARD_PRACTISED, event.cardId(),
				event.practisedAt(), event.durationMs()));
	}

	@EventListener
	void on(LessonCompleted event) {
		events.save(new ActivityEvent(event.userId(), ActivityType.LESSON_COMPLETED, event.lessonId(),
				event.completedAt(), null));
	}

	@EventListener
	void on(DeckCompleted event) {
		events.save(new ActivityEvent(event.userId(), ActivityType.DECK_COMPLETED, event.deckId(),
				event.completedAt(), null));
	}

}
