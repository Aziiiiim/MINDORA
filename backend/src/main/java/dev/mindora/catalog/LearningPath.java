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
 * The ordered route through a domain's lessons and decks, as authored in {@code path.yaml}.
 * <p>
 * The path is content, like lessons. The learner's progress is not stored here: it will reference
 * lessons and cards, so that the path can be reorganized without losing anything.
 */
@Entity
@Table(name = "learning_path")
class LearningPath {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "domain_id", nullable = false, updatable = false)
	private UUID domainId;

	@Column(name = "external_id", nullable = false, updatable = false, length = 100)
	private String externalId;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(length = 1000)
	private String description;

	@Column(name = "archived_at")
	private Instant archivedAt;

	protected LearningPath() {
		// Required by JPA
	}

	LearningPath(UUID domainId, String externalId) {
		this.domainId = Objects.requireNonNull(domainId);
		this.externalId = Objects.requireNonNull(externalId);
	}

	/** Applies the content from the files, restoring the path if it had been archived. */
	void update(String title, String description) {
		this.title = Objects.requireNonNull(title);
		this.description = description;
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

	String getDescription() {
		return description;
	}

	boolean isArchived() {
		return archivedAt != null;
	}

}
