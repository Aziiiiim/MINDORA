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

	protected Deck() {
		// Required by JPA
	}

	Deck(UUID domainId, String externalId) {
		this.domainId = Objects.requireNonNull(domainId);
		this.externalId = Objects.requireNonNull(externalId);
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
