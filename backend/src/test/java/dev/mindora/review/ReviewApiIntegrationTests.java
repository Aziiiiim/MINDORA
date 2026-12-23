package dev.mindora.review;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import dev.mindora.IntegrationTest;
import dev.mindora.catalog.CatalogTestData;

/** The example deck: three cards (hola, buenos días, gracias), both ways. */
@IntegrationTest
class ReviewApiIntegrationTests {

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
	void listsEveryDeckWithItsCardsInDeckOrder() {
		var json = assertThat(mvc.get().uri("/api/review/decks")).hasStatusOk().bodyJson();

		json.extractingPath("$[*].deckId").asArray().containsExactly("greetings-cards");
		json.extractingPath("$[0].domainSlug").isEqualTo("spanish-example");
		json.extractingPath("$[0].domainName").isEqualTo("Spanish (example)");
		json.extractingPath("$[0].deckTitle").isEqualTo("Greetings");
		json.extractingPath("$[0].reversible").isEqualTo(true);
		json.extractingPath("$[0].cards[*].front").asArray().containsExactly("Hola.", "Buenos días.", "Gracias.");
		json.extractingPath("$[0].cards[0].back").isEqualTo("Hello.");
	}

	@Test
	void tellsOneWayDecksApart() {
		jdbc.update("update deck set directions = 'FORWARD'");

		assertThat(mvc.get().uri("/api/review/decks")).bodyJson()
			.extractingPath("$[0].reversible")
			.isEqualTo(false);
	}

	@Test
	void aDeckIsStartedOnceALessonOfItsModuleIsDone() {
		assertThat(mvc.get().uri("/api/review/decks")).bodyJson().extractingPath("$[0].started").isEqualTo(false);

		mvc.put().uri("/api/domains/spanish-example/lessons/greetings/completion").exchange();

		assertThat(mvc.get().uri("/api/review/decks")).bodyJson().extractingPath("$[0].started").isEqualTo(true);
	}

	@Test
	void hidesCardsRemovedFromTheContent() {
		jdbc.update("update card set archived_at = now() where external_id = 'hola'");

		assertThat(mvc.get().uri("/api/review/decks")).bodyJson()
			.extractingPath("$[0].cards[*].front")
			.asArray()
			.containsExactly("Buenos días.", "Gracias.");
	}

}
