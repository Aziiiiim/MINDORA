package dev.mindora.catalog;

import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A module of a learning path. Rebuilt on every import, together with its items. */
@Entity
@Table(name = "path_module")
class PathModule {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "path_id", nullable = false, updatable = false)
	private UUID pathId;

	@Column(name = "external_id", nullable = false, updatable = false, length = 100)
	private String externalId;

	@Column(nullable = false, updatable = false)
	private int position;

	@Column(nullable = false, updatable = false, length = 200)
	private String title;

	protected PathModule() {
		// Required by JPA
	}

	PathModule(UUID pathId, String externalId, int position, String title) {
		this.pathId = Objects.requireNonNull(pathId);
		this.externalId = Objects.requireNonNull(externalId);
		this.position = position;
		this.title = Objects.requireNonNull(title);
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

}
