package dev.mindora.catalog;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A flashcard. Cards are archived rather than deleted when they leave the content files, because
 * review history will reference them.
 */
@Entity
@Table(name = "card")
class Card {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "deck_id", nullable = false, updatable = false)
	private UUID deckId;

	@Column(name = "external_id", nullable = false, updatable = false, length = 100)
	private String externalId;

	@Column(nullable = false)
	private int position;

	@Column(nullable = false, length = 500)
	private String front;

	@Column(nullable = false, length = 500)
	private String back;

	@Column(length = 1000)
	private String note;

	@Column(name = "archived_at")
	private Instant archivedAt;

	/** When the learner captured the card in the app; null for cards from the content files. */
	@Column(name = "captured_at", updatable = false)
	private Instant capturedAt;

	protected Card() {
		// Required by JPA
	}

	Card(UUID deckId, String externalId) {
		this.deckId = Objects.requireNonNull(deckId);
		this.externalId = Objects.requireNonNull(externalId);
	}

	/** A card the learner adds in the app, to a domain's inbox deck. */
	static Card captured(UUID inboxId, int position, String front, String back, String note, Instant now) {
		Card card = new Card(inboxId, UUID.randomUUID().toString());
		card.update(position, front, back, note);
		card.capturedAt = now;
		return card;
	}

	/** Corrects a captured card, e.g. a typo; its review history is kept. */
	void edit(String front, String back, String note) {
		this.front = Objects.requireNonNull(front);
		this.back = Objects.requireNonNull(back);
		this.note = note;
	}

	Instant getCapturedAt() {
		return capturedAt;
	}

	/** Applies the content from the files, restoring the card if it had been archived. */
	void update(int position, String front, String back, String note) {
		this.position = position;
		this.front = Objects.requireNonNull(front);
		this.back = Objects.requireNonNull(back);
		this.note = note;
		this.archivedAt = null;
	}

	void archive(Instant when) {
		if (archivedAt == null) {
			archivedAt = when;
		}
	}

	UUID getId() {
		return id;
	}

	UUID getDeckId() {
		return deckId;
	}

	String getExternalId() {
		return externalId;
	}

	String getFront() {
		return front;
	}

	String getBack() {
		return back;
	}

	String getNote() {
		return note;
	}

	boolean isArchived() {
		return archivedAt != null;
	}

}
