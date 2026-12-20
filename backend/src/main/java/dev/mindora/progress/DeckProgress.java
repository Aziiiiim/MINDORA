package dev.mindora.progress;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A deck the user has marked as done, to move on in the path; its cards are still reviewed.
 * Rows are written by {@link DeckProgressRepository#markDone}.
 */
@Entity
@Table(name = "deck_progress")
class DeckProgress {

	@Id
	private UUID id;

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Column(name = "deck_id", nullable = false, updatable = false)
	private UUID deckId;

	@Column(name = "completed_at", nullable = false, updatable = false)
	private Instant completedAt;

	protected DeckProgress() {
		// Required by JPA
	}

	UUID getDeckId() {
		return deckId;
	}

}
