package dev.mindora.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import dev.mindora.IntegrationTest;
import dev.mindora.catalog.content.ContentReader;
import dev.mindora.catalog.content.ContentSnapshot;

/**
 * Exercises the read API end to end, on the repository's example content imported into PostgreSQL.
 */
@IntegrationTest
class LearningDomainApiIntegrationTests {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private ContentReader reader;

	@Autowired
	private ContentImporter importer;

	@BeforeEach
	void importExampleContent() {
		CatalogTestData.importExampleContent(jdbc, reader, importer);
	}

	@Test
	void listsTheImportedDomains() {
		var json = assertThat(mvc.get().uri("/api/domains")).hasStatusOk().bodyJson();

		json.extractingPath("$[*].slug").asArray().containsExactly("spanish-example");
		json.extractingPath("$[0].name").isEqualTo("Spanish (example)");
		json.extractingPath("$[0].description").isEqualTo("A tiny example domain that documents the content format.");
	}

	@Test
	void describesTheLearningPathOfADomain() {
		var json = assertThat(mvc.get().uri("/api/domains/spanish-example")).hasStatusOk().bodyJson();

		json.extractingPath("$.paths[0].title").isEqualTo("First steps");
		json.extractingPath("$.paths[0].modules[*].title").asArray().containsExactly("Saying hello", "Counting");
		json.extractingPath("$.paths[0].modules[0].steps[*].type").asArray().containsExactly("LESSON", "DECK");
		json.extractingPath("$.paths[0].modules[0].steps[0].id").isEqualTo("greetings");
		json.extractingPath("$.paths[0].modules[0].steps[0].cardCount").isNull();
		json.extractingPath("$.paths[0].modules[0].steps[1].title").isEqualTo("Greetings");
		json.extractingPath("$.paths[0].modules[0].steps[1].cardCount").isEqualTo(3);
	}

	@Test
	void countsOnlyCardsStillInTheFiles() {
		jdbc.update("update card set archived_at = now() where external_id = 'gracias'");

		assertThat(mvc.get().uri("/api/domains/spanish-example")).bodyJson()
			.extractingPath("$.paths[0].modules[0].steps[1].cardCount")
			.isEqualTo(2);
	}

	@Test
	void hidesArchivedDomains() {
		importer.importContent(new ContentSnapshot(List.of()));

		assertThat(mvc.get().uri("/api/domains")).bodyJson().extractingPath("$").asArray().isEmpty();
		assertThat(mvc.get().uri("/api/domains/spanish-example")).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void returnsNotFoundForUnknownSlug() {
		assertThat(mvc.get().uri("/api/domains/unknown")).hasStatus(HttpStatus.NOT_FOUND)
			.bodyJson()
			.extractingPath("$.detail")
			.isEqualTo("No learning domain with slug 'unknown'.");
	}

	@Test
	void doesNotAllowCreatingDomainsThroughTheApi() {
		assertThat(mvc.post().uri("/api/domains").contentType("application/json").content("{\"name\":\"X\"}"))
			.hasStatus(HttpStatus.METHOD_NOT_ALLOWED);
	}

}
