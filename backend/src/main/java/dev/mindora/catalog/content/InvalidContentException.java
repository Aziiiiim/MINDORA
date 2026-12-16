package dev.mindora.catalog.content;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

/** Thrown when the content directory contains errors. Lists all of them, so they can be fixed in one go. */
public class InvalidContentException extends RuntimeException {

	private final List<String> errors;

	InvalidContentException(Path root, List<String> errors) {
		super(errors.stream()
			.map(error -> "  - " + error)
			.collect(Collectors.joining("\n", "Invalid content in " + root.toAbsolutePath().normalize() + ":\n", "")));
		this.errors = List.copyOf(errors);
	}

	public List<String> errors() {
		return errors;
	}

}
