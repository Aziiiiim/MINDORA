package dev.mindora.review;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.Immutable;

/** The status of a card answered at least once. Written by {@link CardStateRepository#save}. */
@Entity
@Immutable
@Table(name = "card_state")
class CardState {

	@Id
	private UUID id;

	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@Column(name = "card_id", nullable = false)
	private UUID cardId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private CardStatus status;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected CardState() {
		// Required by JPA
	}

	UUID getCardId() {
		return cardId;
	}

	CardStatus getStatus() {
		return status;
	}

}
