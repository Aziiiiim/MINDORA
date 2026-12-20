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

import dev.mindora.review.fsrs.Rating;

/** An answer given in free practice: history only, it never changes when a card is due. */
@Entity
@Immutable
@Table(name = "practice_log")
class PracticeLogEntry {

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
	@Column(nullable = false)
	private Rating rating;

	@Column(name = "practised_at", nullable = false)
	private Instant practisedAt;

	@Column(name = "duration_ms")
	private Integer durationMs;

	protected PracticeLogEntry() {
		// Required by JPA
	}

	PracticeLogEntry(UUID userId, UUID cardId, Direction direction, Rating rating, Instant practisedAt,
			Integer durationMs) {
		this.userId = userId;
		this.cardId = cardId;
		this.direction = direction;
		this.rating = rating;
		this.practisedAt = practisedAt;
		this.durationMs = durationMs;
	}

}
