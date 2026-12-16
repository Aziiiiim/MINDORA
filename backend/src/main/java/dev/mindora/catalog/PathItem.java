package dev.mindora.catalog;

import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A step of a module: either a lesson or a deck. */
@Entity
@Table(name = "path_item")
class PathItem {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "module_id", nullable = false, updatable = false)
	private UUID moduleId;

	@Column(nullable = false, updatable = false)
	private int position;

	@Column(name = "lesson_id", updatable = false)
	private UUID lessonId;

	@Column(name = "deck_id", updatable = false)
	private UUID deckId;

	protected PathItem() {
		// Required by JPA
	}

	private PathItem(UUID moduleId, int position, UUID lessonId, UUID deckId) {
		this.moduleId = Objects.requireNonNull(moduleId);
		this.position = position;
		this.lessonId = lessonId;
		this.deckId = deckId;
	}

	static PathItem lesson(UUID moduleId, int position, UUID lessonId) {
		return new PathItem(moduleId, position, Objects.requireNonNull(lessonId), null);
	}

	static PathItem deck(UUID moduleId, int position, UUID deckId) {
		return new PathItem(moduleId, position, null, Objects.requireNonNull(deckId));
	}

	UUID getModuleId() {
		return moduleId;
	}

	/** The lesson of this step, or {@code null} when the step is a deck. */
	UUID getLessonId() {
		return lessonId;
	}

	/** The deck of this step, or {@code null} when the step is a lesson. */
	UUID getDeckId() {
		return deckId;
	}

}
