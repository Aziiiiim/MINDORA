package dev.mindora.catalog;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import dev.mindora.catalog.content.ContentReader;
import dev.mindora.catalog.content.ReviewDirections;

/** A deck of flashcards. Its {@code externalId} is the id from the content files, unique in its domain. */
@Entity
@Table(name = "deck")
class Deck {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "domain_id", nullable = false, updatable = false)
	private UUID domainId;

	@Column(name = "external_id", nullable = false, updatable = false, length = 100)
	private String externalId;

	@Column(nullable = false, length = 200)
	private String title;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private ReviewDirections directions;

	@Column(name = "archived_at")
	private Instant archivedAt;

	/** An inbox of captured cards (ADR 0007): personal data, never touched by the content import. */
	@Column(nullable = false, updatable = false)
	private boolean captured;

	protected Deck() {
		// Required by JPA
	}

	Deck(UUID domainId, String externalId) {
		this.domainId = Objects.requireNonNull(domainId);
		this.externalId = Objects.requireNonNull(externalId);
	}

	/** The deck that receives a domain's captured cards, reviewed in both directions. */
	static Deck inbox(UUID domainId) {
		Deck deck = new Deck(domainId, ContentReader.INBOX_DECK_ID);
		deck.title = "Inbox";
		deck.directions = ReviewDirections.BOTH;
		deck.captured = true;
		return deck;
	}

	boolean isCaptured() {
		return captured;
	}

	/** Applies the content from the files, restoring the deck if it had been archived. */
	void update(String title, ReviewDirections directions) {
		this.title = Objects.requireNonNull(title);
		this.directions = Objects.requireNonNull(directions);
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

	UUID getDomainId() {
		return domainId;
	}

	String getExternalId() {
		return externalId;
	}

	String getTitle() {
		return title;
	}

	ReviewDirections getDirections() {
		return directions;
	}

	boolean isArchived() {
		return archivedAt != null;
	}

}
