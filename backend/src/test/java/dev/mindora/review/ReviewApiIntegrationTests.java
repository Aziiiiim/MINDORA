package dev.mindora.review;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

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
import dev.mindora.catalog.CatalogTestData;

/** Review sessions on the example deck: three cards (hola, buenos días, gracias), reviewed both ways. */
@IntegrationTest
class ReviewApiIntegrationTests {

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
	void startsWithTheFirstNewCardAndWhatEachAnswerWouldDo() {
		var json = assertThat(mvc.get().uri("/api/review/session")).hasStatusOk().bodyJson();

		json.extractingPath("$.card.prompt").isEqualTo("Hola.");
		json.extractingPath("$.card.answer").isEqualTo("Hello.");
		json.extractingPath("$.card.direction").isEqualTo("FORWARD");
		json.extractingPath("$.card.isNew").isEqualTo(true);
		json.extractingPath("$.card.deckTitle").isEqualTo("Greetings");
		json.extractingPath("$.card.intervals.again").isEqualTo(60);
		json.extractingPath("$.card.intervals.hard").isEqualTo(330);
		json.extractingPath("$.card.intervals.good").isEqualTo(600);
		json.extractingPath("$.card.intervals.easy").asNumber().satisfies(
				seconds -> assertThat(seconds.longValue()).isGreaterThanOrEqualTo(Duration.ofDays(1).toSeconds()));
		json.extractingPath("$.newCount").isEqualTo(3);
		json.extractingPath("$.dueCount").isEqualTo(0);
		json.extractingPath("$.nextDueAt").isNull();
	}

	@Test
	void recordsEachAnswerAndMovesOnToTheNextCard() {
		String hola = currentCardId();

		var json = assertThat(answer(hola, "FORWARD", "GOOD", 4200)).hasStatusOk().bodyJson();

		json.extractingPath("$.card.prompt").isEqualTo("Buenos días.");
		json.extractingPath("$.card.note").isEqualTo("Used until around noon.");
		json.extractingPath("$.newCount").isEqualTo(2);
		assertThat(jdbc.queryForMap("select rating, duration_ms, reviewed_at from review_log")).containsEntry("rating",
				"GOOD")
			.containsEntry("duration_ms", 4200);
		assertThat(jdbc.queryForMap("select phase, step from card_state")).containsEntry("phase", "LEARNING")
			.containsEntry("step", 1);
	}

	@Test
	void bringsLearningCardsBackWithinTheSessionThenEnds() {
		answerCurrent("GOOD"); // hola, back in 10 minutes
		answerCurrent("GOOD"); // buenos días
		answerCurrent("GOOD"); // gracias

		// No due or new card left: the learning card due in 10 minutes is shown rather than making you wait.
		var json = assertThat(mvc.get().uri("/api/review/session")).bodyJson();
		json.extractingPath("$.card.prompt").isEqualTo("Hola.");
		json.extractingPath("$.newCount").isEqualTo(0);

		answerCurrent("GOOD");
		answerCurrent("GOOD");
		answerCurrent("GOOD");

		var end = assertThat(mvc.get().uri("/api/review/session")).bodyJson();
		end.extractingPath("$.card").isNull();
		end.extractingPath("$.nextDueAt").isNotNull();
	}

	@Test
	void introducesTheReverseDirectionOnALaterDay() {
		answerCurrent("EASY");
		answerCurrent("EASY");
		answerCurrent("EASY");
		assertThat(mvc.get().uri("/api/review/session")).bodyJson().extractingPath("$.card").isNull();

		clock.set(MONDAY_9AM.plus(Duration.ofDays(1)));

		var json = assertThat(mvc.get().uri("/api/review/session")).bodyJson();
		json.extractingPath("$.card.direction").isEqualTo("REVERSE");
		json.extractingPath("$.card.prompt").isEqualTo("Hello.");
		json.extractingPath("$.card.answer").isEqualTo("Hola.");
		json.extractingPath("$.newCount").isEqualTo(3);
	}

	@Test
	void reviewCardsAreDueFromTheStartOfTheirDay() {
		answerCurrent("EASY");
		Instant due = jdbc.queryForObject("select due_at from card_state", Timestamp.class).toInstant();
		jdbc.update("update card set archived_at = now() where external_id <> 'hola'");

		clock.set(due.minus(Duration.ofDays(1)));
		assertThat(mvc.get().uri("/api/review/session")).bodyJson().extractingPath("$.dueCount").isEqualTo(0);

		clock.set(due.truncatedTo(ChronoUnit.DAYS).plusSeconds(60)); // 00:01 on the due day
		var json = assertThat(mvc.get().uri("/api/review/session")).bodyJson();
		json.extractingPath("$.dueCount").isEqualTo(1);
		json.extractingPath("$.card.prompt").isEqualTo("Hola.");
		json.extractingPath("$.card.isNew").isEqualTo(false);
	}

	@Test
	void hidesCardsRemovedFromTheContentButKeepsTheirHistory() {
		String hola = currentCardId();
		answer(hola, "FORWARD", "AGAIN", null);

		jdbc.update("update card set archived_at = now() where external_id = 'hola'");
		clock.advance(Duration.ofMinutes(5));

		var json = assertThat(mvc.get().uri("/api/review/session")).bodyJson();
		json.extractingPath("$.card.prompt").isEqualTo("Buenos días.");
		json.extractingPath("$.dueCount").isEqualTo(0);
		assertThat(jdbc.queryForObject("select count(*) from card_state", Integer.class)).isEqualTo(1);
		assertThat(answer(hola, "FORWARD", "GOOD", null)).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void rejectsAReverseReviewOfAOneWayDeck() {
		String hola = currentCardId();
		jdbc.update("update deck set directions = 'FORWARD'");

		assertThat(answer(hola, "REVERSE", "GOOD", null)).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void rejectsIncompleteAnswers() {
		assertThat(mvc.post()
			.uri("/api/review/answers")
			.contentType("application/json")
			.content("{\"cardId\":\"%s\",\"direction\":\"FORWARD\"}".formatted(currentCardId())))
			.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(answer(currentCardId(), "FORWARD", "GOOD", -1)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(jdbc.queryForObject("select count(*) from review_log", Integer.class)).isZero();
	}

	private String currentCardId() {
		return JsonPath.read(sessionJson(), "$.card.cardId");
	}

	private void answerCurrent(String rating) {
		String session = sessionJson();
		assertThat(answer(JsonPath.read(session, "$.card.cardId"), JsonPath.read(session, "$.card.direction"), rating,
				null))
			.hasStatusOk();
	}

	private String sessionJson() {
		MvcTestResult result = mvc.get().uri("/api/review/session").exchange();
		try {
			return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
		}
		catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private MvcTestResult answer(String cardId, String direction, String rating, Integer durationMs) {
		return mvc.post()
			.uri("/api/review/answers")
			.contentType("application/json")
			.content("{\"cardId\":\"%s\",\"direction\":\"%s\",\"rating\":\"%s\",\"durationMs\":%s}".formatted(cardId,
					direction, rating, durationMs))
			.exchange();
	}

}
