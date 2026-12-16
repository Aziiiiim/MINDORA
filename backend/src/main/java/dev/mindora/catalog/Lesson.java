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

/** A short Markdown lesson. Its {@code externalId} is the id from the content files, unique in its domain. */
@Entity
@Table(name = "lesson")
class Lesson {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "domain_id", nullable = false, updatable = false)
	private UUID domainId;

	@Column(name = "external_id", nullable = false, updatable = false, length = 100)
	private String externalId;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(nullable = false)
	private String body;

	@Column(name = "archived_at")
	private Instant archivedAt;

	protected Lesson() {
		// Required by JPA
	}

	Lesson(UUID domainId, String externalId) {
		this.domainId = Objects.requireNonNull(domainId);
		this.externalId = Objects.requireNonNull(externalId);
	}

	/** Applies the content from the files, restoring the lesson if it had been archived. */
	void update(String title, String body) {
		this.title = Objects.requireNonNull(title);
		this.body = Objects.requireNonNull(body);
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

	String getBody() {
		return body;
	}

	boolean isArchived() {
		return archivedAt != null;
	}

}
