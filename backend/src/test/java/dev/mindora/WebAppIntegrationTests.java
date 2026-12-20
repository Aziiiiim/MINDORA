package dev.mindora;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Uses a stand-in web app from the test resources ({@code static/}). */
@IntegrationTest
class WebAppIntegrationTests {

	@Autowired
	private MockMvcTester mvc;

	@Test
	void servesTheAppAtTheRoot() {
		// Spring Boot's welcome page: a server-side forward, which MockMvc reports instead of following.
		assertThat(mvc.get().uri("/")).hasStatusOk().hasForwardedUrl("index.html");
	}

	@Test
	void servesTheAppForItsOwnRoutes() {
		var result = assertThat(mvc.get().uri("/domains/bahasa-indonesia/lessons/m1-pronouns")).hasStatusOk();
		result.bodyText().contains("Mindora test app");
		result.headers().hasValue(HttpHeaders.CACHE_CONTROL, "no-cache");
	}

	@Test
	void letsBrowsersKeepHashedAssets() {
		assertThat(mvc.get().uri("/assets/app-abc123.js")).hasStatusOk()
			.headers()
			.hasValue(HttpHeaders.CACHE_CONTROL, "max-age=31536000, public, immutable");
	}

	@Test
	void doesNotAnswerUnknownApiPathsWithTheApp() {
		assertThat(mvc.get().uri("/api/unknown")).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(mvc.get().uri("/assets/missing.js")).hasStatus(HttpStatus.NOT_FOUND);
	}

}
