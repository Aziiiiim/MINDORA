package dev.mindora.notes;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A personal note on a domain, or on one of its lessons. */
@Entity
@Table(name = "note")
class Note {

	@Id
	private UUID id;

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Column(name = "domain_id", nullable = false, updatable = false)
	private UUID domainId;

	@Column(name = "lesson_id", updatable = false)
	private UUID lessonId;

	@Column(nullable = false)
	private String body;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Note() {
		// Required by JPA
	}

	Note(UUID userId, UUID domainId, UUID lessonId, String body, Instant now) {
		this.id = UUID.randomUUID();
		this.userId = userId;
		this.domainId = domainId;
		this.lessonId = lessonId;
		this.body = body;
		this.createdAt = now;
		this.updatedAt = now;
	}

	void edit(String body, Instant now) {
		this.body = body;
		this.updatedAt = now;
	}

	UUID getId() {
		return id;
	}

	UUID getDomainId() {
		return domainId;
	}

	UUID getLessonId() {
		return lessonId;
	}

	String getBody() {
		return body;
	}

	Instant getCreatedAt() {
		return createdAt;
	}

	Instant getUpdatedAt() {
		return updatedAt;
	}

}
