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
 * A field of knowledge the learner studies, such as "Bahasa Indonesia" or "Software Engineering".
 * <p>
 * Domains are data, not code: adding one never requires a code change (see docs/architecture.md).
 * Named {@code LearningDomain} to avoid confusion with the "domain" of domain-driven design and
 * with the SQL {@code DOMAIN} keyword.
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

	protected LearningDomain() {
		// Required by JPA
	}

	LearningDomain(String slug, String name, String description, Instant createdAt) {
		this.slug = Objects.requireNonNull(slug);
		this.name = Objects.requireNonNull(name);
		this.description = description;
		this.createdAt = Objects.requireNonNull(createdAt);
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

	Instant getCreatedAt() {
		return createdAt;
	}

}
