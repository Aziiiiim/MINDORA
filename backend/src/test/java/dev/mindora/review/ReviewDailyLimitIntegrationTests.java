package dev.mindora.review;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import dev.mindora.IntegrationTest;
import dev.mindora.TestClock;
import dev.mindora.catalog.CatalogTestData;
import dev.mindora.review.fsrs.Rating;

/** Runs in a context of its own, for its lower limit: keep it to the tests that need it. */
@IntegrationTest
@TestPropertySource(properties = "mindora.review.new-cards-per-day=2")
class ReviewDailyLimitIntegrationTests {

	@Autowired
	private ReviewService service;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private ApplicationContext context;

	@Autowired
	private TestClock clock;

	@Autowired
	private MockMvcTester mvc;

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
	void introducesNoMoreNewCardsThanTheDailyLimit() {
		assertThat(service.session().newCount()).isEqualTo(2);

		answerNext(Rating.EASY);
		answerNext(Rating.EASY);

		var session = service.session();
		assertThat(session.newCount()).isZero();
		assertThat(session.next()).isNull();

		clock.advance(Duration.ofDays(1));

		// A new day, two new cards again. Yesterday's cards are now introduced the other way round,
		// before the next new card: practising what was seen comes before adding more.
		var nextDay = service.session();
		assertThat(nextDay.newCount()).isEqualTo(2);
		assertThat(nextDay.next().card().front()).isEqualTo("Hola.");
		assertThat(nextDay.next().direction()).isEqualTo(Direction.REVERSE);
	}

	@Test
	void introducesCapturedCardsAtOnceWithoutUsingTheAllowance() {
		capture("Adiós.", "Goodbye.");

		assertThat(service.session().newCount()).as("the captured card, then the 2 path cards").isEqualTo(3);
		assertThat(service.session().next().card().front()).isEqualTo("Adiós.");
		answerNext(Rating.EASY);
		answerNext(Rating.EASY);
		answerNext(Rating.EASY);
		assertThat(service.session().newCount()).isZero();

		capture("Por favor.", "Please.");

		var session = service.session();
		assertThat(session.newCount()).as("a card captured once the limit is reached").isEqualTo(1);
		assertThat(session.next().card().front()).isEqualTo("Por favor.");
	}

	private void capture(String front, String back) {
		assertThat(mvc.post()
			.uri("/api/captures")
			.contentType("application/json")
			.content("{\"domainSlug\":\"spanish-example\",\"front\":\"%s\",\"back\":\"%s\"}".formatted(front, back)))
			.hasStatus(HttpStatus.CREATED);
	}

	private void answerNext(Rating rating) {
		var next = service.session().next();
		UUID cardId = next.card().id();
		service.answer(cardId, next.direction(), rating, null);
	}

}
