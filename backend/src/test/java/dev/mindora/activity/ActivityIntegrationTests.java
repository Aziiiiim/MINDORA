package dev.mindora.activity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import dev.mindora.IntegrationTest;
import dev.mindora.TestClock;
import dev.mindora.activity.ActivityLog.DayActivity;
import dev.mindora.catalog.CatalogTestData;

/** Activity is recorded from what the other modules publish; the tests act through their APIs. */
@IntegrationTest
class ActivityIntegrationTests {

	private static final Instant MONDAY_9AM = Instant.parse("2026-03-02T09:00:00Z");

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
		clock.set(MONDAY_9AM);
	}

	@AfterEach
	void resetClock() {
		clock.reset();
	}

	@Test
	void startsEmpty() {
		assertThat(activity.today()).isEqualTo(new DayActivity(0, Duration.ZERO, 0, 0));
	}

	@Test
	void recordsEveryReviewWithItsDuration() {
		answerCard(4000);
		answerCard(null);
		answerCard(2500);

		DayActivity today = activity.today();
		assertThat(today.reviews()).isEqualTo(3);
		assertThat(today.reviewTime()).isEqualTo(Duration.ofMillis(6500));
	}

	@Test
	void recordsACompletionOnceEvenWhenMarkedTwice() {
		assertThat(mvc.put().uri("/api/domains/spanish-example/lessons/greetings/completion"))
			.hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.put().uri("/api/domains/spanish-example/lessons/greetings/completion"))
			.hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.put().uri("/api/domains/spanish-example/decks/greetings-cards/completion"))
			.hasStatus(HttpStatus.NO_CONTENT);

		assertThat(activity.today().lessonsCompleted()).isEqualTo(1);
		assertThat(activity.today().decksCompleted()).isEqualTo(1);
	}

	@Test
	void keepsTheLogWhenALessonIsMarkedAsNotDone() {
		assertThat(mvc.put().uri("/api/domains/spanish-example/lessons/greetings/completion"))
			.hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.delete().uri("/api/domains/spanish-example/lessons/greetings/completion"))
			.hasStatus(HttpStatus.NO_CONTENT);

		assertThat(jdbc.queryForObject("select count(*) from activity_event", Integer.class))
			.as("the log is append-only")
			.isEqualTo(1);
	}

	@Test
	void countsOnlyTheCurrentDayInTheUsersTimeZone() {
		// The test user's time zone is UTC.
		clock.set(Instant.parse("2026-03-01T23:59:00Z"));
		answerCard(1000);

		clock.set(Instant.parse("2026-03-02T00:01:00Z"));
		assertThat(activity.today().reviews()).isZero();

		answerCard(1000);
		assertThat(activity.today().reviews()).isEqualTo(1);
	}

	@Test
	void doesNotRecordAnAnswerThatIsRejected() {
		assertThat(mvc.post()
			.uri("/api/review/answers")
			.contentType("application/json")
			.content("{\"cardId\":\"00000000-0000-0000-0000-000000000000\",\"direction\":\"FORWARD\",\"answer\":\"KNOWN\"}"))
			.hasStatus(HttpStatus.NOT_FOUND);

		assertThat(activity.today().reviews()).isZero();
	}

	private void answerCard(Integer durationMs) {
		String cardId = jdbc.queryForObject("select id::text from card where external_id = 'hola'", String.class);
		assertThat(mvc.post()
			.uri("/api/review/answers")
			.contentType("application/json")
			.content("{\"cardId\":\"%s\",\"direction\":\"FORWARD\",\"answer\":\"NOT_KNOWN\",\"durationMs\":%s}"
				.formatted(cardId, durationMs)))
			.hasStatus(HttpStatus.NO_CONTENT);
	}

}
