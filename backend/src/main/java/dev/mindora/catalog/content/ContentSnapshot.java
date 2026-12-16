package dev.mindora.catalog.content;

import java.util.List;

/**
 * The validated content of the content directory, ready to be imported. All identifiers are the
 * stable ids written in the files; all references between items have been checked.
 */
public record ContentSnapshot(List<DomainContent> domains) {

	public record DomainContent(String id, String name, String description, PathContent path,
			List<LessonContent> lessons, List<DeckContent> decks) {
	}

	/** The domain's learning path, or {@code null} in {@link DomainContent} when the domain has none yet. */
	public record PathContent(String id, String title, String description, List<ModuleContent> modules) {
	}

	public record ModuleContent(String id, String title, List<ItemRef> items) {
	}

	/** A reference, by id, to a lesson or a deck of the same domain. */
	public record ItemRef(ItemType type, String contentId) {
	}

	public enum ItemType {

		LESSON, DECK

	}

	public record LessonContent(String id, String title, String body) {
	}

	public record DeckContent(String id, String title, ReviewDirections directions, List<CardContent> cards) {
	}

	public record CardContent(String id, String front, String back, String note) {
	}

}
