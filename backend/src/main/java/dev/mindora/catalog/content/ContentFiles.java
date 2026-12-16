package dev.mindora.catalog.content;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * The shape of the content files, as written by hand. Validated on read, then turned into a
 * {@link ContentSnapshot}. The format is documented in the content repository's README and
 * illustrated by {@code content-example/}.
 */
final class ContentFiles {

	static final String ID_PATTERN = "[a-z0-9]+(-[a-z0-9]+)*";

	static final String ID_MESSAGE = "must be lowercase words separated by hyphens, e.g. 'm1-core'";

	private ContentFiles() {
	}

	/** {@code <domain>/domain.yaml} */
	record DomainFile(@NotBlank @Pattern(regexp = ID_PATTERN, message = ID_MESSAGE) String id,
			@NotBlank @Size(max = 100) String name, @Size(max = 1000) String description) {
	}

	/** {@code <domain>/path.yaml} */
	record PathFile(@NotBlank @Pattern(regexp = ID_PATTERN, message = ID_MESSAGE) String id,
			@NotBlank @Size(max = 200) String title, @Size(max = 1000) String description,
			@NotEmpty List<@Valid ModuleFile> modules) {
	}

	record ModuleFile(@NotBlank @Pattern(regexp = ID_PATTERN, message = ID_MESSAGE) String id,
			@NotBlank @Size(max = 200) String title, @NotEmpty List<@Valid ItemFile> items) {
	}

	/** Exactly one of {@code lesson} and {@code deck} is set; checked by the reader. */
	record ItemFile(@Pattern(regexp = ID_PATTERN, message = ID_MESSAGE) String lesson,
			@Pattern(regexp = ID_PATTERN, message = ID_MESSAGE) String deck) {
	}

	/** The front matter of {@code <domain>/lessons/*.md}. */
	record LessonFrontMatter(@NotBlank @Pattern(regexp = ID_PATTERN, message = ID_MESSAGE) String id,
			@NotBlank @Size(max = 200) String title) {
	}

	/** {@code <domain>/decks/*.yaml}. {@code directions} is {@code forward} (default) or {@code both}. */
	record DeckFile(@NotBlank @Pattern(regexp = ID_PATTERN, message = ID_MESSAGE) String id,
			@NotBlank @Size(max = 200) String title,
			@Pattern(regexp = "forward|both", message = "must be 'forward' or 'both'") String directions,
			@NotEmpty List<@Valid CardFile> cards) {
	}

	record CardFile(@NotBlank @Pattern(regexp = ID_PATTERN, message = ID_MESSAGE) String id,
			@NotBlank @Size(max = 500) String front, @NotBlank @Size(max = 500) String back,
			@Size(max = 1000) String note) {
	}

}
