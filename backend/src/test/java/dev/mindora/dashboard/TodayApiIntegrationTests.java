package dev.mindora.dashboard;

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

import com.jayway.jsonpath.JsonPath;

import dev.mindora.IntegrationTest;
import dev.mindora.TestClock;
import dev.mindora.catalog.CatalogTestData;

/** The example content: one path, "First steps", with a lesson and a deck, then a second lesson. */
@IntegrationTest
class TodayApiIntegrationTests {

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
	void showsAFreshStart() {
		var json = assertThat(mvc.get().uri("/api/today")).hasStatusOk().bodyJson();

		json.extractingPath("$.review.dueCount").isEqualTo(0);
		json.extractingPath("$.review.newCount").isEqualTo(3);
		json.extractingPath("$.review.hasCardNow").isEqualTo(true);
		json.extractingPath("$.paths[0].domainSlug").isEqualTo("spanish-example");
		json.extractingPath("$.paths[0].title").isEqualTo("First steps");
		json.extractingPath("$.paths[0].doneSteps").isEqualTo(0);
		json.extractingPath("$.paths[0].totalSteps").isEqualTo(3);
		json.extractingPath("$.paths[0].next.type").isEqualTo("LESSON");
		json.extractingPath("$.paths[0].next.id").isEqualTo("greetings");
		json.extractingPath("$.paths[0].next.moduleTitle").isEqualTo("Saying hello");
		json.extractingPath("$.activity.reviews").isEqualTo(0);
	}

	@Test
	void followsTheStepsMarkedAsDone() {
		assertThat(mvc.put().uri("/api/domains/spanish-example/lessons/greetings/completion"))
			.hasStatus(HttpStatus.NO_CONTENT);

		var json = assertThat(mvc.get().uri("/api/today")).bodyJson();
		json.extractingPath("$.paths[0].next.type").isEqualTo("DECK");
		json.extractingPath("$.paths[0].next.id").isEqualTo("greetings-cards");
		json.extractingPath("$.activity.lessonsCompleted").isEqualTo(1);

		assertThat(mvc.put().uri("/api/domains/spanish-example/decks/greetings-cards/completion"))
			.hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.put().uri("/api/domains/spanish-example/lessons/numbers/completion"))
			.hasStatus(HttpStatus.NO_CONTENT);

		json = assertThat(mvc.get().uri("/api/today")).bodyJson();
		json.extractingPath("$.paths[0].doneSteps").isEqualTo(3);
		json.extractingPath("$.paths[0].next").isNull();
	}

	@Test
	void countsTodaysReviews() {
		String session = json("/api/review/session");
		assertThat(mvc.post()
			.uri("/api/review/answers")
			.contentType("application/json")
			.content("{\"cardId\":\"%s\",\"direction\":\"FORWARD\",\"rating\":\"GOOD\",\"durationMs\":3000}"
				.formatted((String) JsonPath.read(session, "$.card.cardId"))))
			.hasStatusOk();

		var json = assertThat(mvc.get().uri("/api/today")).bodyJson();
		json.extractingPath("$.activity.reviews").isEqualTo(1);
		json.extractingPath("$.activity.reviewSeconds").isEqualTo(3);
		json.extractingPath("$.review.newCount").isEqualTo(2);
	}

	@Test
	void isEmptyWithoutContent() {
		CatalogTestData.clear(jdbc);

		var json = assertThat(mvc.get().uri("/api/today")).hasStatusOk().bodyJson();
		json.extractingPath("$.paths").asArray().isEmpty();
		json.extractingPath("$.review.hasCardNow").isEqualTo(false);
		json.extractingPath("$.review.nextDueAt").isNull();
	}

	private String json(String uri) {
		try {
			return mvc.get().uri(uri).exchange().getResponse().getContentAsString(StandardCharsets.UTF_8);
		}
		catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}

}
