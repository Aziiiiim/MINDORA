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
class LessonProgressApiIntegrationTests {

	private static final String PROGRESS = "/api/domains/spanish-example/progress";

	private static final String GREETINGS = "/api/domains/spanish-example/lessons/greetings/completion";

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
	void startsWithNoLessonDone() {
		assertThat(mvc.get().uri(PROGRESS)).hasStatusOk()
			.bodyJson()
			.extractingPath("$.completedLessons")
			.asArray()
			.isEmpty();
	}

	@Test
	void marksALessonAsDoneAndNotDone() {
		assertThat(mvc.put().uri(GREETINGS)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.get().uri(PROGRESS)).bodyJson()
			.extractingPath("$.completedLessons")
			.asArray()
			.containsExactly("greetings");

		assertThat(mvc.delete().uri(GREETINGS)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.get().uri(PROGRESS)).bodyJson()
			.extractingPath("$.completedLessons")
			.asArray()
			.isEmpty();
	}

	@Test
	void markingTwiceKeepsTheFirstCompletion() {
		assertThat(mvc.put().uri(GREETINGS)).hasStatus(HttpStatus.NO_CONTENT);
		var firstCompletion = jdbc.queryForObject("select completed_at from lesson_progress", Object.class);

		assertThat(mvc.put().uri(GREETINGS)).hasStatus(HttpStatus.NO_CONTENT);

		assertThat(jdbc.queryForObject("select count(*) from lesson_progress", Integer.class)).isEqualTo(1);
		assertThat(jdbc.queryForObject("select completed_at from lesson_progress", Object.class))
			.isEqualTo(firstCompletion);
	}

	@Test
	void unmarkingALessonThatIsNotDoneChangesNothing() {
		assertThat(mvc.delete().uri(GREETINGS)).hasStatus(HttpStatus.NO_CONTENT);
	}

	@Test
	void rejectsUnknownLessonsAndDomains() {
		assertThat(mvc.put().uri("/api/domains/spanish-example/lessons/unknown/completion"))
			.hasStatus(HttpStatus.NOT_FOUND);
		assertThat(mvc.put().uri("/api/domains/unknown/lessons/greetings/completion")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(mvc.get().uri("/api/domains/unknown/progress")).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void keepsProgressWhenTheContentIsImportedAgain() {
		assertThat(mvc.put().uri(GREETINGS)).hasStatus(HttpStatus.NO_CONTENT);

		CatalogTestData.importExampleContent(context);

		assertThat(mvc.get().uri(PROGRESS)).bodyJson()
			.extractingPath("$.completedLessons")
			.asArray()
			.containsExactly("greetings");
	}

	@Test
	void hidesProgressOnArchivedLessons() {
		assertThat(mvc.put().uri(GREETINGS)).hasStatus(HttpStatus.NO_CONTENT);

		jdbc.update("update lesson set archived_at = now() where external_id = 'greetings'");

		assertThat(mvc.get().uri(PROGRESS)).bodyJson()
			.extractingPath("$.completedLessons")
			.asArray()
			.isEmpty();
		assertThat(jdbc.queryForObject("select count(*) from lesson_progress", Integer.class))
			.as("progress is kept, in case the lesson comes back")
			.isEqualTo(1);
	}

}
