package dev.mindora.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import dev.mindora.IntegrationTest;

/**
 * Uses its own MockMvc, without the session cookie that the other integration tests send by default.
 */
@IntegrationTest
class SessionApiIntegrationTests {

	@Autowired
	private WebApplicationContext context;

	@Autowired
	private PasswordGate gate;

	private MockMvcTester mvc;

	@BeforeEach
	void signedOut() {
		mvc = MockMvcTester.create(MockMvcBuilders.webAppContextSetup(context).addFilters(gate).build());
	}

	@Test
	void closesTheApiWithoutTheCookie() {
		assertThat(mvc.get().uri("/api/today")).hasStatus(HttpStatus.UNAUTHORIZED)
			.bodyJson()
			.extractingPath("$.detail")
			.isEqualTo("Enter the password to use Mindora.");
		assertThat(mvc.post().uri("/api/notes").contentType("application/json").content("{}"))
			.hasStatus(HttpStatus.UNAUTHORIZED);
		assertThat(mvc.get().uri("/api/session")).hasStatusOk()
			.bodyJson()
			.extractingPath("$.authenticated")
			.isEqualTo(false);
	}

	@Test
	void keepsTheApiDocumentationPublic() {
		assertThat(mvc.get().uri("/v3/api-docs")).hasStatusOk();
	}

	@Test
	void opensWithTheRightPassword() {
		MvcTestResult login = open(TestSession.PASSWORD);

		assertThat(login).hasStatus(HttpStatus.NO_CONTENT);
		String setCookie = login.getResponse().getHeader(HttpHeaders.SET_COOKIE);
		assertThat(setCookie).startsWith("mindora_session=")
			.contains("HttpOnly", "SameSite=Lax", "Max-Age=" + Duration.ofDays(365).toSeconds())
			.doesNotContain("Secure");

		Cookie cookie = login.getResponse().getCookie("mindora_session");
		assertThat(mvc.get().uri("/api/today").cookie(cookie)).hasStatusOk();
		assertThat(mvc.get().uri("/api/session").cookie(cookie)).bodyJson()
			.extractingPath("$.authenticated")
			.isEqualTo(true);
	}

	@Test
	void marksTheCookieSecureOverHttps() {
		MvcTestResult login = mvc.post()
			.uri("https://mindora.example/api/session")
			.contentType("application/json")
			.content("{\"password\":\"%s\"}".formatted(TestSession.PASSWORD))
			.exchange();

		assertThat(login.getResponse().getHeader(HttpHeaders.SET_COOKIE)).contains("Secure");
	}

	@Test
	void refusesAWrongPasswordOrAForgedCookie() {
		MvcTestResult login = open("admin");

		assertThat(login).hasStatus(HttpStatus.UNAUTHORIZED);
		assertThat(login.getResponse().getHeader(HttpHeaders.SET_COOKIE)).isNull();
		assertThat(mvc.get().uri("/api/today").cookie(new Cookie("mindora_session", "forged")))
			.hasStatus(HttpStatus.UNAUTHORIZED);
	}

	private MvcTestResult open(String password) {
		return mvc.post()
			.uri("/api/session")
			.contentType("application/json")
			.content("{\"password\":\"%s\"}".formatted(password))
			.exchange();
	}

}
