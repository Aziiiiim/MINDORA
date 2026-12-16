package dev.mindora.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import dev.mindora.TestcontainersConfiguration;

/**
 * Exercises the HTTP API end to end against a real PostgreSQL schema created by Flyway.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LearningDomainApiIntegrationTests {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	void cleanDatabase() {
		jdbc.execute("truncate table learning_domain");
	}

	@Test
	void createsDomainAndReturnsItsLocation() {
		MvcTestResult result = create("""
				{"name": "  Bahasa Indonesia ", "description": "Indonesian language"}
				""");

		assertThat(result).hasStatus(HttpStatus.CREATED)
			.hasHeader("Location", "/api/domains/bahasa-indonesia");
		assertThat(result).bodyJson().extractingPath("$.slug").isEqualTo("bahasa-indonesia");
		assertThat(result).bodyJson().extractingPath("$.name").isEqualTo("Bahasa Indonesia");
		assertThat(result).bodyJson().extractingPath("$.id").isNotNull();
		assertThat(result).bodyJson().extractingPath("$.createdAt").isNotNull();
	}

	@Test
	void persistsCreatedDomains() {
		create("""
				{"name": "Software Engineering"}
				""");

		assertThat(mvc.get().uri("/api/domains/software-engineering")).hasStatusOk()
			.bodyJson()
			.extractingPath("$.name")
			.isEqualTo("Software Engineering");
	}

	@Test
	void returnsTheSameCreationTimestampAsTheStoredOne() throws Exception {
		MvcTestResult created = create("""
				{"name": "Software Engineering"}
				""");
		String createdAt = JsonPath.read(created.getResponse().getContentAsString(), "$.createdAt");

		assertThat(mvc.get().uri("/api/domains/software-engineering")).bodyJson()
			.extractingPath("$.createdAt")
			.isEqualTo(createdAt);
	}

	@Test
	void listsDomainsSortedByName() {
		create("""
				{"name": "Software Engineering"}
				""");
		create("""
				{"name": "Bahasa Indonesia"}
				""");

		assertThat(mvc.get().uri("/api/domains")).hasStatusOk()
			.bodyJson()
			.extractingPath("$[*].name")
			.asArray()
			.containsExactly("Bahasa Indonesia", "Software Engineering");
	}

	@Test
	void storesBlankDescriptionAsNull() {
		MvcTestResult result = create("""
				{"name": "Finance & Trading", "description": "   "}
				""");

		assertThat(result).bodyJson().extractingPath("$.description").isNull();
	}

	@Test
	void rejectsDomainWhoseSlugAlreadyExists() {
		create("""
				{"name": "Islam & Qur'an"}
				""");

		MvcTestResult duplicate = create("""
				{"name": "islam & quran"}
				""");

		assertThat(duplicate).hasStatus(HttpStatus.CONFLICT)
			.bodyJson()
			.extractingPath("$.detail")
			.asString()
			.contains("islam-quran");
	}

	@Test
	void rejectsBlankName() {
		assertThat(create("""
				{"name": "  "}
				""")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void rejectsNameWithoutLatinLettersOrDigits() {
		assertThat(create("""
				{"name": "القرآن"}
				""")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void rejectsTooLongName() {
		assertThat(create("""
				{"name": "%s"}
				""".formatted("a".repeat(101)))).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void returnsNotFoundForUnknownSlug() {
		assertThat(mvc.get().uri("/api/domains/unknown")).hasStatus(HttpStatus.NOT_FOUND);
	}

	private MvcTestResult create(String json) {
		return mvc.post().uri("/api/domains").contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

}
