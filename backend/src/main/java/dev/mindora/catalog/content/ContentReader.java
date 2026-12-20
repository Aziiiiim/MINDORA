package dev.mindora.catalog.content;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.hibernate.validator.HibernateValidator;

import org.springframework.stereotype.Component;

import dev.mindora.catalog.content.ContentFiles.CardFile;
import dev.mindora.catalog.content.ContentFiles.DeckFile;
import dev.mindora.catalog.content.ContentFiles.DomainFile;
import dev.mindora.catalog.content.ContentFiles.ItemFile;
import dev.mindora.catalog.content.ContentFiles.LessonFrontMatter;
import dev.mindora.catalog.content.ContentFiles.ModuleFile;
import dev.mindora.catalog.content.ContentFiles.PathFile;
import dev.mindora.catalog.content.ContentSnapshot.CardContent;
import dev.mindora.catalog.content.ContentSnapshot.DeckContent;
import dev.mindora.catalog.content.ContentSnapshot.DomainContent;
import dev.mindora.catalog.content.ContentSnapshot.ItemRef;
import dev.mindora.catalog.content.ContentSnapshot.ItemType;
import dev.mindora.catalog.content.ContentSnapshot.LessonContent;
import dev.mindora.catalog.content.ContentSnapshot.ModuleContent;
import dev.mindora.catalog.content.ContentSnapshot.PathContent;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.dataformat.yaml.YAMLMapper;

/**
 * Reads and validates the content directory. It never touches the database: it either returns a
 * complete, consistent {@link ContentSnapshot} or throws an {@link InvalidContentException} listing
 * every problem found.
 *
 * <pre>
 * &lt;root&gt;/&lt;domain-id&gt;/domain.yaml
 *                     path.yaml           (optional)
 *                     lessons/*.md
 *                     decks/*.yaml
 * </pre>
 *
 * A directory is a domain when it holds any of these files or folders. Other directories, such as
 * {@code .git} or a folder of source material next to the domains, are ignored; a directory that
 * has content but no {@code domain.yaml} is reported.
 */
@Component
public class ContentReader {

	/** The id of each domain's inbox of captured cards (ADR 0007): no deck in the files may use it. */
	public static final String INBOX_DECK_ID = "inbox";

	private static final String FRONT_MATTER_DELIMITER = "---\n";

	private final ObjectMapper yaml = YAMLMapper.builder()
		// A misspelt property must be reported, not silently ignored.
		.enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
		.build();

	/** Messages in English whatever the machine's locale, so errors read the same everywhere. */
	private final Validator validator = Validation.byProvider(HibernateValidator.class)
		.configure()
		.defaultLocale(Locale.ENGLISH)
		.buildValidatorFactory()
		.getValidator();

	public ContentSnapshot read(Path root) {
		Problems problems = new Problems(root);
		List<DomainContent> domains = subdirectories(root).stream()
			.map(directory -> readDomain(directory, problems))
			.flatMap(Optional::stream)
			.toList();
		problems.throwIfAny();
		return new ContentSnapshot(domains);
	}

	private Optional<DomainContent> readDomain(Path directory, Problems problems) {
		Path domainFile = directory.resolve("domain.yaml");
		if (!Files.isRegularFile(domainFile)) {
			problems.add(directory, "missing domain.yaml (this folder has lessons, decks or a path)");
			return Optional.empty();
		}
		Optional<DomainFile> domain = parseYaml(domainFile, DomainFile.class, problems);
		domain.filter(d -> d.id() != null && !d.id().equals(directory.getFileName().toString()))
			.ifPresent(d -> problems.add(domainFile, "id '%s' must match the folder name '%s'".formatted(d.id(),
					directory.getFileName())));

		List<LessonContent> lessons = readAll(directory.resolve("lessons"), ".md", file -> readLesson(file, problems));
		List<DeckContent> decks = readAll(directory.resolve("decks"), ".yaml", file -> readDeck(file, problems));
		reportDuplicates(directory.resolve("lessons"), "lesson", lessons.stream().map(LessonContent::id), problems);
		reportDuplicates(directory.resolve("decks"), "deck", decks.stream().map(DeckContent::id), problems);
		if (decks.stream().anyMatch(deck -> INBOX_DECK_ID.equals(deck.id()))) {
			problems.add(directory.resolve("decks"),
					"deck id '%s' is reserved for the cards captured in the app".formatted(INBOX_DECK_ID));
		}

		Path pathFile = directory.resolve("path.yaml");
		PathContent path = Files.isRegularFile(pathFile)
				? parseYaml(pathFile, PathFile.class, problems).map(p -> toPath(pathFile, p, lessons, decks, problems))
					.orElse(null)
				: null;

		return domain.map(d -> new DomainContent(d.id(), d.name().strip(), blankToNull(d.description()), path, lessons,
				decks));
	}

	private Optional<LessonContent> readLesson(Path file, Problems problems) {
		String text = readText(file).replace("\r\n", "\n").replace("﻿", "");
		int end = text.indexOf("\n" + FRONT_MATTER_DELIMITER, FRONT_MATTER_DELIMITER.length() - 1);
		if (!text.startsWith(FRONT_MATTER_DELIMITER) || end < 0) {
			problems.add(file, "must start with a front matter block between two '---' lines");
			return Optional.empty();
		}
		String frontMatter = text.substring(FRONT_MATTER_DELIMITER.length(), end);
		String body = text.substring(end + 1 + FRONT_MATTER_DELIMITER.length()).strip();
		if (body.isEmpty()) {
			problems.add(file, "the lesson has no content after its front matter");
		}
		return parseYaml(file, frontMatter, LessonFrontMatter.class, problems)
			.map(meta -> new LessonContent(meta.id(), meta.title().strip(), body));
	}

	private Optional<DeckContent> readDeck(Path file, Problems problems) {
		return parseYaml(file, DeckFile.class, problems).map(deck -> {
			reportDuplicates(file, "card", deck.cards().stream().map(CardFile::id), problems);
			List<CardContent> cards = deck.cards()
				.stream()
				.map(card -> new CardContent(card.id(), card.front().strip(), card.back().strip(), blankToNull(card.note())))
				.toList();
			ReviewDirections directions = "both".equals(deck.directions()) ? ReviewDirections.BOTH
					: ReviewDirections.FORWARD;
			return new DeckContent(deck.id(), deck.title().strip(), directions, cards);
		});
	}

	private PathContent toPath(Path file, PathFile path, List<LessonContent> lessons, List<DeckContent> decks,
			Problems problems) {
		Set<String> lessonIds = Set.copyOf(lessons.stream().map(LessonContent::id).toList());
		Set<String> deckIds = Set.copyOf(decks.stream().map(DeckContent::id).toList());
		Set<String> referenced = new HashSet<>();
		reportDuplicates(file, "module", path.modules().stream().map(ModuleFile::id), problems);

		List<ModuleContent> modules = path.modules().stream().map(module -> {
			List<ItemRef> items = new ArrayList<>();
			for (ItemFile item : module.items()) {
				String where = "module '%s': ".formatted(module.id());
				if ((item.lesson() == null) == (item.deck() == null)) {
					problems.add(file, where + "each item must reference exactly one 'lesson' or 'deck'");
					continue;
				}
				ItemRef ref = item.lesson() != null ? new ItemRef(ItemType.LESSON, item.lesson())
						: new ItemRef(ItemType.DECK, item.deck());
				Set<String> known = ref.type() == ItemType.LESSON ? lessonIds : deckIds;
				String kind = ref.type().name().toLowerCase();
				if (!known.contains(ref.contentId())) {
					problems.add(file, where + "unknown %s '%s'".formatted(kind, ref.contentId()));
				}
				else if (!referenced.add(ref.type() + ":" + ref.contentId())) {
					problems.add(file, where + "%s '%s' already appears in the path".formatted(kind, ref.contentId()));
				}
				items.add(ref);
			}
			return new ModuleContent(module.id(), module.title().strip(), items);
		}).toList();

		return new PathContent(path.id(), path.title().strip(), blankToNull(path.description()), modules);
	}

	private <T> Optional<T> parseYaml(Path file, Class<T> type, Problems problems) {
		return parseYaml(file, readText(file), type, problems);
	}

	private <T> Optional<T> parseYaml(Path file, String text, Class<T> type, Problems problems) {
		T value;
		try {
			value = yaml.readValue(text, type);
		}
		catch (JacksonException ex) {
			String line = ex.getLocation() != null ? " (line %d)".formatted(ex.getLocation().getLineNr()) : "";
			problems.add(file, ex.getOriginalMessage() + line);
			return Optional.empty();
		}
		if (value == null) {
			problems.add(file, "the file is empty");
			return Optional.empty();
		}
		var violations = validator.validate(value);
		violations.stream()
			.map(violation -> "'%s' %s".formatted(violation.getPropertyPath(), violation.getMessage()))
			.sorted()
			.forEach(message -> problems.add(file, message));
		return violations.isEmpty() ? Optional.of(value) : Optional.empty();
	}

	private static <T> List<T> readAll(Path directory, String extension, Function<Path, Optional<T>> reader) {
		if (!Files.isDirectory(directory)) {
			return List.of();
		}
		try (Stream<Path> files = Files.list(directory)) {
			return files.filter(file -> file.getFileName().toString().endsWith(extension))
				.sorted()
				.map(reader)
				.flatMap(Optional::stream)
				.toList();
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	private static boolean looksLikeADomain(Path directory) {
		return Files.isRegularFile(directory.resolve("domain.yaml"))
				|| Files.isRegularFile(directory.resolve("path.yaml"))
				|| Files.isDirectory(directory.resolve("lessons")) || Files.isDirectory(directory.resolve("decks"));
	}

	private static List<Path> subdirectories(Path root) {
		try (Stream<Path> entries = Files.list(root)) {
			return entries.filter(Files::isDirectory)
				.filter(directory -> !directory.getFileName().toString().startsWith("."))
				.filter(ContentReader::looksLikeADomain)
				.sorted()
				.toList();
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	private static void reportDuplicates(Path where, String kind, Stream<String> ids, Problems problems) {
		Set<String> seen = new HashSet<>();
		ids.filter(id -> !seen.add(id))
			.distinct()
			.forEach(id -> problems.add(where, "duplicate %s id '%s'".formatted(kind, id)));
	}

	private static String readText(Path file) {
		try {
			return Files.readString(file, StandardCharsets.UTF_8);
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}

	/** Collects problems with paths relative to the content root, for readable messages. */
	private static final class Problems {

		private final Path root;

		private final List<String> messages = new ArrayList<>();

		Problems(Path root) {
			this.root = root;
		}

		void add(Path where, String message) {
			String relative = root.relativize(where).toString().replace('\\', '/');
			messages.add(relative + ": " + message);
		}

		void throwIfAny() {
			if (!messages.isEmpty()) {
				throw new InvalidContentException(root, messages);
			}
		}

	}

}
