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

import org.hibernate.annotations.Immutable;

/**
 * One answer to a card. The log is append-only: entries are never updated or deleted. Entries older
 * than ADR 0009 hold the names of that time (AGAIN, GOOD, EASY), so the log is not read through this
 * entity.
 */
@Entity
@Immutable
@Table(name = "review_log")
class ReviewLogEntry {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@Column(name = "card_id", nullable = false)
	private UUID cardId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private Direction direction;

	@Enumerated(EnumType.STRING)
	@Column(name = "rating", nullable = false)
	private Answer answer;

	@Column(name = "reviewed_at", nullable = false)
	private Instant reviewedAt;

	@Column(name = "duration_ms")
	private Integer durationMs;

	protected ReviewLogEntry() {
		// Required by JPA
	}

	ReviewLogEntry(UUID userId, UUID cardId, Direction direction, Answer answer, Instant reviewedAt,
			Integer durationMs) {
		this.userId = userId;
		this.cardId = cardId;
		this.direction = direction;
		this.answer = answer;
		this.reviewedAt = reviewedAt;
		this.durationMs = durationMs;
	}

}
