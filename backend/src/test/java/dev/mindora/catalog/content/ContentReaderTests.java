package dev.mindora.catalog.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import dev.mindora.catalog.content.ContentSnapshot.CardContent;
import dev.mindora.catalog.content.ContentSnapshot.DomainContent;
import dev.mindora.catalog.content.ContentSnapshot.ItemRef;
import dev.mindora.catalog.content.ContentSnapshot.ItemType;

class ContentReaderTests {

	private final ContentReader reader = new ContentReader();

	@TempDir
	Path root;

	@BeforeEach
	void writeValidDomain() throws IOException {
		write("lang/domain.yaml", """
				id: lang
				name: A language
				""");
		write("lang/lessons/intro.md", """
				---
				id: intro
				title: Introduction
				---

				Some **Markdown**.
				""");
		write("lang/decks/basics.yaml", """
				id: basics
				title: Basics
				directions: both
				cards:
				  - id: hello
				    front: Halo
				    back: Bonjour
				    note: Informal
				""");
		write("lang/path.yaml", """
				id: main
				title: Main path
				modules:
				  - id: m1
				    title: Module one
				    items:
				      - lesson: intro
				      - deck: basics
				""");
	}

	@Test
	void readsTheRepositoryExampleContent() {
		ContentSnapshot snapshot = reader.read(Path.of("../content-example"));

		assertThat(snapshot.domains()).singleElement().satisfies(domain -> {
			assertThat(domain.id()).isEqualTo("spanish-example");
			assertThat(domain.path().modules()).hasSize(2);
			assertThat(domain.lessons()).hasSize(2);
			assertThat(domain.decks()).singleElement().satisfies(deck -> assertThat(deck.cards()).hasSize(3));
		});
	}

	@Test
	void readsDomainLessonsDecksAndPath() {
		DomainContent domain = reader.read(root).domains().getFirst();

		assertThat(domain.name()).isEqualTo("A language");
		assertThat(domain.description()).isNull();
		assertThat(domain.lessons()).singleElement().satisfies(lesson -> {
			assertThat(lesson.title()).isEqualTo("Introduction");
			assertThat(lesson.body()).isEqualTo("Some **Markdown**.");
		});
		assertThat(domain.decks()).singleElement().satisfies(deck -> {
			assertThat(deck.directions()).isEqualTo(ReviewDirections.BOTH);
			assertThat(deck.cards()).containsExactly(new CardContent("hello", "Halo", "Bonjour", "Informal"));
		});
		assertThat(domain.path().modules()).singleElement()
			.satisfies(module -> assertThat(module.items()).containsExactly(new ItemRef(ItemType.LESSON, "intro"),
					new ItemRef(ItemType.DECK, "basics")));
	}

	@Test
	void acceptsWindowsLineEndingsInLessons() throws IOException {
		write("lang/lessons/intro.md", "---\r\nid: intro\r\ntitle: Introduction\r\n---\r\n\r\nBody\r\n");

		assertThat(reader.read(root).domains().getFirst().lessons().getFirst().body()).isEqualTo("Body");
	}

	@Test
	void reviewsForwardOnlyWhenDirectionsAreNotGiven() throws IOException {
		write("lang/decks/basics.yaml", """
				id: basics
				title: Basics
				cards:
				  - id: hello
				    front: Halo
				    back: Bonjour
				""");

		assertThat(reader.read(root).domains().getFirst().decks().getFirst().directions())
			.isEqualTo(ReviewDirections.FORWARD);
	}

	@Test
	void allowsADomainWithoutPath() throws IOException {
		Files.delete(root.resolve("lang/path.yaml"));

		assertThat(reader.read(root).domains().getFirst().path()).isNull();
	}

	@Test
	void ignoresHiddenDirectories() throws IOException {
		Files.createDirectories(root.resolve(".git/objects"));

		assertThat(reader.read(root).domains()).hasSize(1);
	}

	@Test
	void reportsEveryProblemAtOnceWithTheFileConcerned() throws IOException {
		write("lang/decks/basics.yaml", """
				id: basics
				title: Basics
				cards:
				  - id: hello
				    front: Halo
				    back: Bonjour
				  - id: hello
				    front: Hai
				    back: Salut
				""");
		write("lang/path.yaml", """
				id: main
				title: Main path
				modules:
				  - id: m1
				    title: Module one
				    items:
				      - lesson: missing-lesson
				""");
		write("lang/lessons/broken.md", "No front matter here.");

		assertThatExceptionOfType(InvalidContentException.class).isThrownBy(() -> reader.read(root))
			.satisfies(ex -> assertThat(ex.errors()).containsExactlyInAnyOrder(
					"lang/decks/basics.yaml: duplicate card id 'hello'",
					"lang/path.yaml: module 'm1': unknown lesson 'missing-lesson'",
					"lang/lessons/broken.md: must start with a front matter block between two '---' lines"));
	}

	@Test
	void rejectsMisspeltProperties() throws IOException {
		write("lang/domain.yaml", """
				id: lang
				name: A language
				desciption: typo
				""");

		assertThatExceptionOfType(InvalidContentException.class).isThrownBy(() -> reader.read(root))
			.satisfies(ex -> assertThat(ex.errors()).singleElement()
				.asString()
				.startsWith("lang/domain.yaml: ")
				.contains("desciption"));
	}

	@Test
	void rejectsInvalidValues() throws IOException {
		write("lang/decks/basics.yaml", """
				id: Basics Deck
				title: Basics
				directions: sideways
				cards:
				  - id: hello
				    front: Halo
				    back: ""
				""");

		assertThatExceptionOfType(InvalidContentException.class).isThrownBy(() -> reader.read(root))
			.satisfies(ex -> assertThat(ex.errors()).contains(
					"lang/decks/basics.yaml: 'cards[0].back' must not be blank",
					"lang/decks/basics.yaml: 'directions' must be 'forward' or 'both'",
					"lang/decks/basics.yaml: 'id' must be lowercase words separated by hyphens, e.g. 'm1-core'"));
	}

	@Test
	void requiresTheDomainIdToMatchItsFolder() throws IOException {
		write("lang/domain.yaml", """
				id: other
				name: A language
				""");

		assertThatExceptionOfType(InvalidContentException.class).isThrownBy(() -> reader.read(root))
			.satisfies(ex -> assertThat(ex.errors())
				.containsExactly("lang/domain.yaml: id 'other' must match the folder name 'lang'"));
	}

	@Test
	void reservesTheInboxDeckIdForCapturedCards() throws IOException {
		write("lang/decks/inbox.yaml", """
				id: inbox
				title: My inbox
				cards:
				  - id: one
				    front: Satu
				    back: Un
				""");

		assertThatExceptionOfType(InvalidContentException.class).isThrownBy(() -> reader.read(root))
			.satisfies(ex -> assertThat(ex.errors())
				.containsExactly("lang/decks: deck id 'inbox' is reserved for the cards captured in the app"));
	}

	@Test
	void requiresADomainFileInEveryFolderWithContent() throws IOException {
		Files.createDirectories(root.resolve("spanish/lessons"));

		assertThatExceptionOfType(InvalidContentException.class).isThrownBy(() -> reader.read(root))
			.satisfies(ex -> assertThat(ex.errors())
				.containsExactly("spanish: missing domain.yaml (this folder has lessons, decks or a path)"));
	}

	@Test
	void ignoresFoldersWithoutContent() throws IOException {
		Files.createDirectories(root.resolve("sources/to-scan"));
		Files.writeString(root.resolve("sources/to-scan/book.pdf"), "not content");

		assertThat(reader.read(root).domains()).hasSize(1);
	}

	@Test
	void rejectsPathItemsWithBothOrNoTarget() throws IOException {
		write("lang/path.yaml", """
				id: main
				title: Main path
				modules:
				  - id: m1
				    title: Module one
				    items:
				      - lesson: intro
				        deck: basics
				""");

		assertThatExceptionOfType(InvalidContentException.class).isThrownBy(() -> reader.read(root))
			.satisfies(ex -> assertThat(ex.errors()).containsExactly(
					"lang/path.yaml: module 'm1': each item must reference exactly one 'lesson' or 'deck'"));
	}

	private void write(String relativePath, String content) throws IOException {
		Path file = root.resolve(relativePath);
		Files.createDirectories(file.getParent());
		Files.writeString(file, content);
	}

}
