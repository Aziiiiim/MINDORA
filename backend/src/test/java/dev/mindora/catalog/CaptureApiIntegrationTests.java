package dev.mindora.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;

import dev.mindora.IntegrationTest;
import dev.mindora.TestClock;

/** Quick capture on the example content, whose deck has three cards reviewed both ways. */
@IntegrationTest
class CaptureApiIntegrationTests {

	private static final Instant MONDAY_9AM = Instant.parse("2026-03-02T09:00:00Z");

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private ApplicationContext context;

	@Autowired
	private TestClock clock;

	@BeforeEach
	void resetContentAndTime() {
		CatalogTestData.resetToExampleContent(jdbc, context);
		clock.set(MONDAY_9AM);
	}

	@AfterEach
	void resetClock() {
		clock.reset();
	}

	@Test
	void capturesACardIntoTheDomainsInbox() {
		var json = assertThat(capture("spanish-example", "  Adiós.  ", "Goodbye.", "  ")).hasStatus(HttpStatus.CREATED)
			.bodyJson();

		json.extractingPath("$.front").isEqualTo("Adiós.");
		json.extractingPath("$.back").isEqualTo("Goodbye.");
		json.extractingPath("$.note").isNull();
		json.extractingPath("$.domainName").isEqualTo("Spanish (example)");
		json.extractingPath("$.capturedAt").isEqualTo("2026-03-02T09:00:00Z");
		assertThat(jdbc.queryForObject("select count(*) from deck where captured and external_id = 'inbox'",
				Integer.class))
			.isEqualTo(1);
	}

	@Test
	void reusesTheInbox() {
		capture("spanish-example", "Adiós.", "Goodbye.", null);
		capture("spanish-example", "Por favor.", "Please.", null);

		assertThat(jdbc.queryForObject("select count(*) from deck where captured", Integer.class)).isEqualTo(1);
		assertThat(mvc.get().uri("/api/captures")).bodyJson()
			.extractingPath("$[*].front")
			.asArray()
			.containsExactlyInAnyOrder("Adiós.", "Por favor.");
	}

	@Test
	void comesBeforeTheNewCardsOfThePaths() {
		capture("spanish-example", "Adiós.", "Goodbye.", null);

		var session = assertThat(mvc.get().uri("/api/review/session")).bodyJson();
		session.extractingPath("$.card.prompt").isEqualTo("Adiós.");
		session.extractingPath("$.newCount").isEqualTo(4);
	}

	@Test
	void survivesAContentImport() {
		capture("spanish-example", "Adiós.", "Goodbye.", null);

		CatalogTestData.importExampleContent(context);

		assertThat(mvc.get().uri("/api/captures")).bodyJson().extractingPath("$").asArray().hasSize(1);
		assertThat(jdbc.queryForObject("select count(*) from card where captured_at is not null and archived_at is null",
				Integer.class))
			.isEqualTo(1);
	}

	@Test
	void fixesATypoAndKeepsTheReviewHistory() {
		String id = id(capture("spanish-example", "Adios.", "Goodbye.", null));
		answerCurrent("GOOD");

		assertThat(mvc.put()
			.uri("/api/captures/" + id)
			.contentType("application/json")
			.content("{\"front\":\"Adiós.\",\"back\":\"Goodbye.\",\"note\":\"Also: hasta luego.\"}"))
			.hasStatusOk()
			.bodyJson()
			.extractingPath("$.front")
			.isEqualTo("Adiós.");
		assertThat(jdbc.queryForObject("select count(*) from review_log where card_id = ?::uuid", Integer.class, id))
			.isEqualTo(1);
	}

	@Test
	void removesACapturedCardFromReview() {
		String id = id(capture("spanish-example", "Adiós.", "Goodbye.", null));

		assertThat(mvc.delete().uri("/api/captures/" + id)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.delete().uri("/api/captures/" + id)).as("idempotent").hasStatus(HttpStatus.NO_CONTENT);

		assertThat(mvc.get().uri("/api/captures")).bodyJson().extractingPath("$").asArray().isEmpty();
		assertThat(mvc.get().uri("/api/review/session")).bodyJson()
			.extractingPath("$.card.prompt")
			.isEqualTo("Hola.");
	}

	@Test
	void doesNotLetContentCardsBeEditedOrRemoved() {
		String contentCard = jdbc.queryForObject("select id::text from card where external_id = 'hola'", String.class);

		assertThat(mvc.put()
			.uri("/api/captures/" + contentCard)
			.contentType("application/json")
			.content("{\"front\":\"x\",\"back\":\"y\"}")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(mvc.delete().uri("/api/captures/" + contentCard)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(jdbc.queryForObject("select archived_at is null from card where external_id = 'hola'",
				Boolean.class))
			.isTrue();
	}

	@Test
	void rejectsInvalidCards() {
		assertThat(capture("spanish-example", " ", "Goodbye.", null)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(capture("spanish-example", "x".repeat(501), "Goodbye.", null)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(capture("unknown", "Adiós.", "Goodbye.", null)).hasStatus(HttpStatus.NOT_FOUND);
	}

	private MvcTestResult capture(String domain, String front, String back, String note) {
		String noteJson = (note != null) ? "\"" + note + "\"" : "null";
		return mvc.post()
			.uri("/api/captures")
			.contentType("application/json")
			.content("{\"domainSlug\":\"%s\",\"front\":\"%s\",\"back\":\"%s\",\"note\":%s}".formatted(domain, front,
					back, noteJson))
			.exchange();
	}

	private void answerCurrent(String rating) {
		String session = body(mvc.get().uri("/api/review/session").exchange());
		assertThat(mvc.post()
			.uri("/api/review/answers")
			.contentType("application/json")
			.content("{\"cardId\":\"%s\",\"direction\":\"%s\",\"rating\":\"%s\"}".formatted(
					(String) JsonPath.read(session, "$.card.cardId"), (String) JsonPath.read(session, "$.card.direction"),
					rating)))
			.hasStatusOk();
	}

	private static String id(MvcTestResult result) {
		return JsonPath.read(body(result), "$.id");
	}

	private static String body(MvcTestResult result) {
		try {
			return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
		}
		catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}

}
