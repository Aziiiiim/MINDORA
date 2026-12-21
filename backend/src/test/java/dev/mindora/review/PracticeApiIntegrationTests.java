package dev.mindora.review;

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
import dev.mindora.activity.ActivityLog;
import dev.mindora.catalog.CatalogTestData;

/** Free practice on the example deck: three cards (hola, buenos días, gracias), reviewed both ways. */
@IntegrationTest
class PracticeApiIntegrationTests {

	private static final String CARDS = "/api/practice/decks/spanish-example/greetings-cards/cards";

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private ApplicationContext context;

	@Autowired
	private TestClock clock;

	@Autowired
	private ActivityLog activity;

	@BeforeEach
	void resetContentAndTime() {
		CatalogTestData.resetToExampleContent(jdbc, context);
		clock.set(Instant.parse("2026-03-02T09:00:00Z"));
	}

	@AfterEach
	void resetClock() {
		clock.reset();
	}

	@Test
	void hasNothingToPractiseBeforeAnyLessonOrReview() {
		assertThat(mvc.get().uri("/api/practice/decks")).hasStatusOk().bodyJson().extractingPath("$").asArray().isEmpty();
		assertThat(mvc.get().uri(CARDS)).hasStatusOk().bodyJson().extractingPath("$").asArray().isEmpty();
	}

	@Test
	void offersTheCardsAlreadyMetInReviewInTheDirectionsMet() {
		reviewCurrent("EASY");
		reviewCurrent("EASY");

		var decks = assertThat(mvc.get().uri("/api/practice/decks")).bodyJson();
		decks.extractingPath("$[0].deckId").isEqualTo("greetings-cards");
		decks.extractingPath("$[0].deckTitle").isEqualTo("Greetings");
		decks.extractingPath("$[0].cardCount").isEqualTo(2);

		var cards = assertThat(mvc.get().uri(CARDS)).bodyJson();
		cards.extractingPath("$[*].prompt").asArray().containsExactly("Hola.", "Buenos días.");
		cards.extractingPath("$[*].direction").asArray().containsOnly("FORWARD");
	}

	@Test
	void opensTheWholeDeckBothWaysOnceALessonOfItsModuleIsDone() {
		assertThat(mvc.put().uri(completionOf("greetings"))).hasStatus(HttpStatus.NO_CONTENT);

		assertThat(mvc.get().uri("/api/practice/decks")).bodyJson().extractingPath("$[0].cardCount").isEqualTo(6);
		var cards = assertThat(mvc.get().uri(CARDS)).bodyJson();
		cards.extractingPath("$[*].prompt")
			.asArray()
			.containsExactly("Hola.", "Hello.", "Buenos días.", "Good morning.", "Gracias.", "Thank you.");

		assertThat(mvc.delete().uri(completionOf("greetings"))).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.get().uri("/api/practice/decks")).bodyJson().extractingPath("$").asArray().isEmpty();
	}

	@Test
	void keepsTheDecksOfOtherModulesClosed() {
		assertThat(mvc.put().uri(completionOf("numbers"))).hasStatus(HttpStatus.NO_CONTENT);

		assertThat(mvc.get().uri("/api/practice/decks")).bodyJson().extractingPath("$").asArray().isEmpty();
	}

	@Test
	void leavesACardNeverReviewedNew() {
		mvc.put().uri(completionOf("greetings")).exchange();
		String sessionBefore = body(mvc.get().uri("/api/review/session").exchange());
		String cardId = JsonPath.read(sessionBefore, "$.card.cardId");

		assertThat(practise(cardId, "FORWARD", "EASY", 1000)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(practise(cardId, "REVERSE", "AGAIN", 1000)).hasStatus(HttpStatus.NO_CONTENT);

		assertThat(jdbc.queryForObject("select count(*) from card_state", Integer.class)).isZero();
		assertThat(body(mvc.get().uri("/api/review/session").exchange())).isEqualTo(sessionBefore);
	}

	@Test
	void neverChangesTheSchedule() {
		String cardId = reviewCurrent("GOOD");
		String stateBefore = cardState(cardId);
		int reviewsBefore = jdbc.queryForObject("select count(*) from review_log", Integer.class);

		for (int i = 0; i < 5; i++) {
			assertThat(practise(cardId, "FORWARD", (i % 2 == 0) ? "AGAIN" : "EASY", 1500))
				.hasStatus(HttpStatus.NO_CONTENT);
		}

		assertThat(cardState(cardId)).isEqualTo(stateBefore);
		assertThat(jdbc.queryForObject("select count(*) from review_log", Integer.class)).isEqualTo(reviewsBefore);
		assertThat(jdbc.queryForObject("select count(*) from practice_log", Integer.class)).isEqualTo(5);
	}

	@Test
	void countsPracticeInTheDaysActivity() {
		String cardId = reviewCurrent("GOOD");
		practise(cardId, "FORWARD", "GOOD", 2000);
		practise(cardId, "FORWARD", "AGAIN", 1000);

		var today = activity.today();
		assertThat(today.reviews()).isEqualTo(1);
		assertThat(today.practised()).isEqualTo(2);
		assertThat(mvc.get().uri("/api/today")).bodyJson().extractingPath("$.activity.practised").isEqualTo(2);
	}

	@Test
	void rejectsUnknownCardsAndDecks() {
		assertThat(practise("00000000-0000-0000-0000-000000000000", "FORWARD", "GOOD", null))
			.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(mvc.get().uri("/api/practice/decks/spanish-example/unknown/cards")).hasStatus(HttpStatus.NOT_FOUND);
	}

	private static String completionOf(String lessonId) {
		return "/api/domains/spanish-example/lessons/%s/completion".formatted(lessonId);
	}

	private String reviewCurrent(String rating) {
		String session = body(mvc.get().uri("/api/review/session").exchange());
		String cardId = JsonPath.read(session, "$.card.cardId");
		assertThat(mvc.post()
			.uri("/api/review/answers")
			.contentType("application/json")
			.content("{\"cardId\":\"%s\",\"direction\":\"%s\",\"rating\":\"%s\"}".formatted(cardId,
					(String) JsonPath.read(session, "$.card.direction"), rating)))
			.hasStatusOk();
		return cardId;
	}

	private MvcTestResult practise(String cardId, String direction, String rating, Integer durationMs) {
		return mvc.post()
			.uri("/api/practice/answers")
			.contentType("application/json")
			.content("{\"cardId\":\"%s\",\"direction\":\"%s\",\"rating\":\"%s\",\"durationMs\":%s}".formatted(cardId,
					direction, rating, durationMs))
			.exchange();
	}

	private String cardState(String cardId) {
		return jdbc.queryForObject(
				"select phase || ' ' || stability || ' ' || difficulty || ' ' || due_at || ' ' || version from card_state where card_id = ?::uuid",
				String.class, cardId);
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
