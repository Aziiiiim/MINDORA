package dev.mindora.review;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.assertj.core.api.ObjectArrayAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import dev.mindora.IntegrationTest;
import dev.mindora.catalog.CatalogTestData;

/** Review on demand, on the example deck: three cards (hola, buenos días, gracias), both ways. */
@IntegrationTest
class ReviewApiIntegrationTests {

	private static final String ALL_BUT_MASTERED = "&status=NEW,NOT_KNOWN,HARD,KNOWN";

	private static final String GREETINGS = "/api/review/session?deck=spanish-example/greetings-cards";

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
	void drawsTheCardsOfTheChosenDecks() {
		var json = assertThat(mvc.get().uri(GREETINGS + ALL_BUT_MASTERED + "&direction=FORWARD")).hasStatusOk()
			.bodyJson();

		json.extractingPath("$[*].prompt")
			.asArray()
			.containsExactlyInAnyOrder("Hola.", "Buenos días.", "Gracias.");
		json.extractingPath("$[0].status").isEqualTo("NEW");
		json.extractingPath("$[0].deckTitle").isEqualTo("Greetings");
	}

	@Test
	void drawsNoMoreCardsThanAsked() {
		assertThat(mvc.get().uri(GREETINGS + ALL_BUT_MASTERED + "&direction=BOTH&count=2")).hasStatusOk()
			.bodyJson()
			.extractingPath("$")
			.asArray()
			.hasSize(2);
	}

	@Test
	void showsTheOtherSideFirstInTheReverseDirection() {
		answer("hola", "REVERSE", "HARD");

		var json = assertThat(mvc.get().uri(GREETINGS + "&status=HARD&direction=REVERSE")).bodyJson();
		json.extractingPath("$[*].prompt").asArray().containsExactly("Hello.");
		json.extractingPath("$[0].answer").isEqualTo("Hola.");
	}

	@Test
	void asksOneWayDecksFrontFirstWhateverTheDirection() {
		jdbc.update("update deck set directions = 'FORWARD'");

		assertThat(mvc.get().uri(GREETINGS + ALL_BUT_MASTERED + "&direction=REVERSE")).bodyJson()
			.extractingPath("$[*].direction")
			.asArray()
			.containsOnly("FORWARD");
		assertThat(answer("hola", "REVERSE", "KNOWN")).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void theLastAnswerDecidesTheStatusAndEveryAnswerIsKept() {
		assertThat(answer("hola", "FORWARD", "NOT_KNOWN")).hasStatus(HttpStatus.NO_CONTENT);
		assertPrompts("NOT_KNOWN").containsExactly("Hola.");

		answer("hola", "REVERSE", "KNOWN");

		assertPrompts("NOT_KNOWN").isEmpty();
		assertPrompts("KNOWN").containsExactly("Hola.");
		assertThat(jdbc.queryForList("select rating from review_log order by reviewed_at", String.class))
			.containsExactlyInAnyOrder("NOT_KNOWN", "KNOWN");
	}

	@Test
	void leavesOutMasteredCards() {
		answer("hola", "FORWARD", "MASTERED");

		assertPrompts("NEW,NOT_KNOWN,HARD,KNOWN").containsExactlyInAnyOrder("Buenos días.", "Gracias.");
	}

	@Test
	void listsTheCardsOfADeckInItsOrderWithTheirStatus() {
		answer("gracias", "FORWARD", "HARD");

		var json = assertThat(mvc.get().uri("/api/review/decks/spanish-example/greetings-cards")).hasStatusOk()
			.bodyJson();
		json.extractingPath("$.deckTitle").isEqualTo("Greetings");
		json.extractingPath("$.domainName").isEqualTo("Spanish (example)");
		json.extractingPath("$.cards[*].front").asArray().containsExactly("Hola.", "Buenos días.", "Gracias.");
		json.extractingPath("$.cards[*].status").asArray().containsExactly("NEW", "NEW", "HARD");
		assertThat(mvc.get().uri("/api/review/decks/spanish-example/nope")).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void setsACardAsideAndBringsItBackAmongTheKnownOnes() {
		String mastered = "/api/review/cards/%s/mastered".formatted(cardId("hola"));

		assertThat(mvc.put().uri(mastered)).hasStatus(HttpStatus.NO_CONTENT);
		assertPrompts("MASTERED").containsExactly("Hola.");

		assertThat(mvc.delete().uri(mastered)).hasStatus(HttpStatus.NO_CONTENT);
		assertPrompts("MASTERED").isEmpty();
		assertPrompts("KNOWN").containsExactly("Hola.");
		assertThat(jdbc.queryForObject("select count(*) from review_log", Integer.class)).as("not answers").isZero();
	}

	@Test
	void bringingBackACardThatIsNotMasteredChangesNothing() {
		answer("hola", "FORWARD", "NOT_KNOWN");

		assertThat(mvc.delete().uri("/api/review/cards/%s/mastered".formatted(cardId("hola"))))
			.hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.delete().uri("/api/review/cards/%s/mastered".formatted(cardId("gracias"))))
			.hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.delete().uri("/api/review/cards/%s/mastered".formatted(UUID.randomUUID())))
			.hasStatus(HttpStatus.NOT_FOUND);

		assertPrompts("NOT_KNOWN").containsExactly("Hola.");
		assertPrompts("NEW").containsExactlyInAnyOrder("Buenos días.", "Gracias.");
	}

	@Test
	void countsTheCardsOfEachDeckByStatus() {
		answer("hola", "FORWARD", "MASTERED");
		answer("gracias", "FORWARD", "HARD");

		var json = assertThat(mvc.get().uri("/api/review/decks")).hasStatusOk().bodyJson();
		json.extractingPath("$[0].deckId").isEqualTo("greetings-cards");
		json.extractingPath("$[0].counts.unseen").isEqualTo(1);
		json.extractingPath("$[0].counts.hard").isEqualTo(1);
		json.extractingPath("$[0].counts.mastered").isEqualTo(1);
		json.extractingPath("$[0].counts.known").isEqualTo(0);
	}

	@Test
	void aDeckIsStartedOnceALessonOfItsModuleIsDone() {
		assertThat(mvc.get().uri("/api/review/decks")).bodyJson().extractingPath("$[0].started").isEqualTo(false);

		mvc.put().uri("/api/domains/spanish-example/lessons/greetings/completion").exchange();

		assertThat(mvc.get().uri("/api/review/decks")).bodyJson().extractingPath("$[0].started").isEqualTo(true);
	}

	@Test
	void aDeckIsStartedOnceOneOfItsCardsIsAnswered() {
		answer("hola", "FORWARD", "NOT_KNOWN");

		assertThat(mvc.get().uri("/api/review/decks")).bodyJson().extractingPath("$[0].started").isEqualTo(true);
	}

	@Test
	void hidesCardsRemovedFromTheContentButKeepsTheirHistory() {
		answer("hola", "FORWARD", "NOT_KNOWN");
		jdbc.update("update card set archived_at = now() where external_id = 'hola'");

		assertPrompts("NOT_KNOWN").isEmpty();
		assertThat(answer("hola", "FORWARD", "KNOWN")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(jdbc.queryForObject("select count(*) from card_state", Integer.class)).isEqualTo(1);
	}

	@Test
	void rejectsUnknownDecksAndInvalidSessions() {
		String rest = ALL_BUT_MASTERED + "&direction=FORWARD";
		assertThat(mvc.get().uri("/api/review/session?deck=spanish-example/nope" + rest))
			.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(mvc.get().uri("/api/review/session?deck=nope" + rest)).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(mvc.get().uri(GREETINGS + rest + "&count=0")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(mvc.get().uri(GREETINGS + "&status=NOPE&direction=FORWARD")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void rejectsIncompleteAnswers() {
		assertThat(post("{\"cardId\":\"%s\",\"direction\":\"FORWARD\"}".formatted(cardId("hola"))))
			.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(post("{\"cardId\":\"%s\",\"direction\":\"FORWARD\",\"answer\":\"KNOWN\",\"durationMs\":-1}"
			.formatted(cardId("hola"))))
			.hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(jdbc.queryForObject("select count(*) from review_log", Integer.class)).isZero();
	}

	private ObjectArrayAssert<Object> assertPrompts(String statuses) {
		return assertThat(mvc.get().uri(GREETINGS + "&direction=FORWARD&status=" + statuses)).hasStatusOk()
			.bodyJson()
			.extractingPath("$[*].prompt")
			.asArray();
	}

	private MvcTestResult answer(String card, String direction, String answer) {
		return post("{\"cardId\":\"%s\",\"direction\":\"%s\",\"answer\":\"%s\"}".formatted(cardId(card), direction,
				answer));
	}

	private MvcTestResult post(String body) {
		return mvc.post().uri("/api/review/answers").contentType("application/json").content(body).exchange();
	}

	private UUID cardId(String externalId) {
		return jdbc.queryForObject("select id from card where external_id = ?", UUID.class, externalId);
	}

}
