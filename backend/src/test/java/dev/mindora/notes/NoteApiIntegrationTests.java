package dev.mindora.notes;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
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
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;

import dev.mindora.IntegrationTest;
import dev.mindora.TestClock;
import dev.mindora.catalog.CatalogTestData;

@IntegrationTest
class NoteApiIntegrationTests {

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
	void createsANoteOnALesson() {
		var json = assertThat(create("spanish-example", "greetings", "Hola is used all day long."))
			.hasStatus(HttpStatus.CREATED)
			.bodyJson();

		json.extractingPath("$.body").isEqualTo("Hola is used all day long.");
		json.extractingPath("$.domainSlug").isEqualTo("spanish-example");
		json.extractingPath("$.domainName").isEqualTo("Spanish (example)");
		json.extractingPath("$.lessonId").isEqualTo("greetings");
		json.extractingPath("$.lessonTitle").isEqualTo("Greetings");
		json.extractingPath("$.createdAt").isEqualTo("2026-03-02T09:00:00Z");
	}

	@Test
	void createsANoteOnADomain() {
		assertThat(create("spanish-example", null, "Practise with Lucía.")).hasStatus(HttpStatus.CREATED)
			.bodyJson()
			.extractingPath("$.lessonId")
			.isNull();
	}

	@Test
	void listsNotesMostRecentlyChangedFirst() {
		String first = id(create("spanish-example", "greetings", "First"));
		clock.advance(Duration.ofMinutes(1));
		create("spanish-example", null, "Second");
		clock.advance(Duration.ofMinutes(1));
		assertThat(edit(first, "First, edited")).hasStatusOk();

		assertThat(mvc.get().uri("/api/notes")).hasStatusOk()
			.bodyJson()
			.extractingPath("$[*].body")
			.asArray()
			.containsExactly("First, edited", "Second");
	}

	@Test
	void filtersByDomainAndByLesson() {
		create("spanish-example", "greetings", "On greetings");
		create("spanish-example", "numbers", "On numbers");
		create("spanish-example", null, "On the domain");

		assertThat(mvc.get().uri("/api/notes?domain=spanish-example")).bodyJson()
			.extractingPath("$")
			.asArray()
			.hasSize(3);
		assertThat(mvc.get().uri("/api/notes?domain=spanish-example&lesson=greetings")).bodyJson()
			.extractingPath("$[*].body")
			.asArray()
			.containsExactly("On greetings");
	}

	@Test
	void editsAndDeletesANote() {
		String id = id(create("spanish-example", null, "Draft"));
		clock.advance(Duration.ofHours(1));

		var json = assertThat(edit(id, "Final")).hasStatusOk().bodyJson();
		json.extractingPath("$.body").isEqualTo("Final");
		json.extractingPath("$.createdAt").isEqualTo("2026-03-02T09:00:00Z");
		json.extractingPath("$.updatedAt").isEqualTo("2026-03-02T10:00:00Z");

		assertThat(mvc.delete().uri("/api/notes/" + id)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.delete().uri("/api/notes/" + id)).as("idempotent").hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.get().uri("/api/notes")).bodyJson().extractingPath("$").asArray().isEmpty();
	}

	@Test
	void rejectsInvalidNotes() {
		assertThat(create("spanish-example", null, "   ")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(create("spanish-example", null, "x".repeat(20_001))).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(create("unknown", null, "Note")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(create("spanish-example", "unknown", "Note")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(edit("00000000-0000-0000-0000-000000000000", "Note")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(mvc.get().uri("/api/notes?lesson=greetings")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void keepsNotesWhenTheirLessonIsArchived() {
		create("spanish-example", "greetings", "Still mine");

		jdbc.update("update lesson set archived_at = now() where external_id = 'greetings'");

		var json = assertThat(mvc.get().uri("/api/notes")).bodyJson();
		json.extractingPath("$[0].body").isEqualTo("Still mine");
		json.extractingPath("$[0].lessonTitle").isEqualTo("Greetings");
	}

	@Test
	void keepsNotesWhenTheContentIsImportedAgain() {
		create("spanish-example", "greetings", "Still here");

		CatalogTestData.importExampleContent(context);

		assertThat(mvc.get().uri("/api/notes")).bodyJson().extractingPath("$").asArray().hasSize(1);
	}

	private MvcTestResult create(String domain, String lesson, String body) {
		String lessonJson = (lesson != null) ? "\"" + lesson + "\"" : "null";
		return mvc.post()
			.uri("/api/notes")
			.contentType("application/json")
			.content("{\"domainSlug\":\"%s\",\"lessonId\":%s,\"body\":\"%s\"}".formatted(domain, lessonJson, body))
			.exchange();
	}

	private MvcTestResult edit(String id, String body) {
		return mvc.put()
			.uri("/api/notes/" + id)
			.contentType("application/json")
			.content("{\"body\":\"%s\"}".formatted(body))
			.exchange();
	}

	private static String id(MvcTestResult result) {
		try {
			return JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.id");
		}
		catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}

}
