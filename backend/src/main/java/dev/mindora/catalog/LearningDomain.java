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
 * A field of knowledge the learner studies, such as "Bahasa Indonesia".
 * <p>
 * Domains are content: they are defined in the content repository and imported (ADR 0004), and
 * their slug is the id written in {@code domain.yaml}. Named {@code LearningDomain} to avoid
 * confusion with the "domain" of domain-driven design and with the SQL {@code DOMAIN} keyword.
 */
@Entity
@Table(name = "learning_domain")
class LearningDomain {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, unique = true, length = 100)
	private String slug;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(length = 1000)
	private String description;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "archived_at")
	private Instant archivedAt;

	protected LearningDomain() {
		// Required by JPA
	}

	LearningDomain(String slug, Instant createdAt) {
		this.slug = Objects.requireNonNull(slug);
		this.createdAt = Objects.requireNonNull(createdAt);
	}

	/** Applies the content from the files, restoring the domain if it had been archived. */
	void update(String name, String description) {
		this.name = Objects.requireNonNull(name);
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

	String getSlug() {
		return slug;
	}

	String getName() {
		return name;
	}

	String getDescription() {
		return description;
	}

	boolean isArchived() {
		return archivedAt != null;
	}

}
