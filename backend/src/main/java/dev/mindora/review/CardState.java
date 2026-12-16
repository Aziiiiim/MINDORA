package dev.mindora.review;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import dev.mindora.review.fsrs.CardMemory;
import dev.mindora.review.fsrs.Phase;

/** The scheduling state of one card, in one direction, for one user. */
@Entity
@Table(name = "card_state")
class CardState {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Column(name = "card_id", nullable = false, updatable = false)
	private UUID cardId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false)
	private Direction direction;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private Phase phase;

	private Integer step;

	@Column(nullable = false)
	private double stability;

	@Column(nullable = false)
	private double difficulty;

	@Column(name = "due_at", nullable = false)
	private Instant dueAt;

	@Column(name = "last_reviewed_at", nullable = false)
	private Instant lastReviewedAt;

	@Column(name = "introduced_at", nullable = false, updatable = false)
	private Instant introducedAt;

	/** Rejects the second of two concurrent answers to the same card, e.g. after a double tap. */
	@Version
	private Long version;

	protected CardState() {
		// Required by JPA
	}

	/** The state of a card after its first review. */
	CardState(UUID userId, UUID cardId, Direction direction, CardMemory memory) {
		this.userId = userId;
		this.cardId = cardId;
		this.direction = direction;
		this.introducedAt = memory.lastReview();
		apply(memory);
	}

	void apply(CardMemory memory) {
		this.phase = memory.phase();
		this.step = memory.step();
		this.stability = memory.stability();
		this.difficulty = memory.difficulty();
		this.dueAt = memory.due();
		this.lastReviewedAt = memory.lastReview();
	}

	CardMemory memory() {
		return new CardMemory(phase, step, stability, difficulty, lastReviewedAt, dueAt);
	}

	UUID getCardId() {
		return cardId;
	}

	Direction getDirection() {
		return direction;
	}

	Phase getPhase() {
		return phase;
	}

	Instant getDueAt() {
		return dueAt;
	}

	Instant getIntroducedAt() {
		return introducedAt;
	}

}
