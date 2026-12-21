package dev.mindora.progress;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import dev.mindora.IntegrationTest;
import dev.mindora.catalog.CatalogTestData;

@IntegrationTest
class DeckProgressApiIntegrationTests {

	private static final String PROGRESS = "/api/domains/spanish-example/progress";

	private static final String GREETINGS_CARDS = "/api/domains/spanish-example/decks/greetings-cards/completion";

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private ApplicationContext context;

	@BeforeEach
	void resetContent() {
		CatalogTestData.resetToExampleContent(jdbc, context);
	}

	@Test
	void startsWithNoDeckDone() {
		assertThat(mvc.get().uri(PROGRESS)).hasStatusOk()
			.bodyJson()
			.extractingPath("$.completedDecks")
			.asArray()
			.isEmpty();
	}

	@Test
	void marksADeckAsDoneAndNotDone() {
		assertThat(mvc.put().uri(GREETINGS_CARDS)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.get().uri(PROGRESS)).bodyJson()
			.extractingPath("$.completedDecks")
			.asArray()
			.containsExactly("greetings-cards");

		assertThat(mvc.delete().uri(GREETINGS_CARDS)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.get().uri(PROGRESS)).bodyJson()
			.extractingPath("$.completedDecks")
			.asArray()
			.isEmpty();
	}

	@Test
	void keepsDecksAndLessonsApart() {
		assertThat(mvc.put().uri(GREETINGS_CARDS)).hasStatus(HttpStatus.NO_CONTENT);

		assertThat(mvc.get().uri(PROGRESS)).bodyJson()
			.extractingPath("$.completedLessons")
			.asArray()
			.isEmpty();
	}

	@Test
	void markingTwiceKeepsTheFirstCompletion() {
		assertThat(mvc.put().uri(GREETINGS_CARDS)).hasStatus(HttpStatus.NO_CONTENT);
		var firstCompletion = jdbc.queryForObject("select completed_at from deck_progress", Object.class);

		assertThat(mvc.put().uri(GREETINGS_CARDS)).hasStatus(HttpStatus.NO_CONTENT);

		assertThat(jdbc.queryForObject("select count(*) from deck_progress", Integer.class)).isEqualTo(1);
		assertThat(jdbc.queryForObject("select completed_at from deck_progress", Object.class))
			.isEqualTo(firstCompletion);
	}

	@Test
	void unmarkingADeckThatIsNotDoneChangesNothing() {
		assertThat(mvc.delete().uri(GREETINGS_CARDS)).hasStatus(HttpStatus.NO_CONTENT);
	}

	@Test
	void rejectsUnknownDecksAndDomains() {
		assertThat(mvc.put().uri("/api/domains/spanish-example/decks/unknown/completion"))
			.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(mvc.put().uri("/api/domains/unknown/decks/greetings-cards/completion"))
			.hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void keepsProgressWhenTheContentIsImportedAgain() {
		assertThat(mvc.put().uri(GREETINGS_CARDS)).hasStatus(HttpStatus.NO_CONTENT);

		CatalogTestData.importExampleContent(context);

		assertThat(mvc.get().uri(PROGRESS)).bodyJson()
			.extractingPath("$.completedDecks")
			.asArray()
			.containsExactly("greetings-cards");
	}

	@Test
	void hidesProgressOnArchivedDecks() {
		assertThat(mvc.put().uri(GREETINGS_CARDS)).hasStatus(HttpStatus.NO_CONTENT);

		jdbc.update("update deck set archived_at = now() where external_id = 'greetings-cards'");

		assertThat(mvc.get().uri(PROGRESS)).bodyJson()
			.extractingPath("$.completedDecks")
			.asArray()
			.isEmpty();
		assertThat(jdbc.queryForObject("select count(*) from deck_progress", Integer.class))
			.as("progress is kept, in case the deck comes back")
			.isEqualTo(1);
	}

	@Test
	void keepsTheDeckInReviewOnceDone() {
		assertThat(mvc.put().uri(GREETINGS_CARDS)).hasStatus(HttpStatus.NO_CONTENT);

		assertThat(mvc.get().uri("/api/review/decks")).hasStatusOk()
			.bodyJson()
			.extractingPath("$[*].deckId")
			.asArray()
			.containsExactly("greetings-cards");
	}

}
