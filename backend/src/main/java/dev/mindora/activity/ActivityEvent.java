package dev.mindora.activity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Something the learner did. Append-only: never updated or deleted. */
@Entity
@Table(name = "activity_event")
class ActivityEvent {

	@Id
	private UUID id;

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false)
	private ActivityType type;

	@Column(name = "ref_id", nullable = false, updatable = false)
	private UUID refId;

	@Column(name = "occurred_at", nullable = false, updatable = false)
	private Instant occurredAt;

	@Column(name = "duration_ms", updatable = false)
	private Integer durationMs;

	protected ActivityEvent() {
		// Required by JPA
	}

	ActivityEvent(UUID userId, ActivityType type, UUID refId, Instant occurredAt, Integer durationMs) {
		this.id = UUID.randomUUID();
		this.userId = userId;
		this.type = type;
		this.refId = refId;
		this.occurredAt = occurredAt;
		this.durationMs = durationMs;
	}

}
