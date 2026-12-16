package dev.mindora.progress;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A lesson the user has marked as done. Rows are written by {@link LessonProgressRepository#markDone}. */
@Entity
@Table(name = "lesson_progress")
class LessonProgress {

	@Id
	private UUID id;

	@Column(name = "user_id", nullable = false, updatable = false)
	private UUID userId;

	@Column(name = "lesson_id", nullable = false, updatable = false)
	private UUID lessonId;

	@Column(name = "completed_at", nullable = false, updatable = false)
	private Instant completedAt;

	protected LessonProgress() {
		// Required by JPA
	}

	UUID getLessonId() {
		return lessonId;
	}

}
