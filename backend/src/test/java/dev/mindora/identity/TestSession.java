package dev.mindora.identity;

import jakarta.servlet.http.Cookie;

import org.springframework.http.ResponseCookie;

/** The password used by integration tests, and the session cookie it opens. */
public final class TestSession {

	public static final String PASSWORD = "test-password";

	private TestSession() {
	}

	public static Cookie cookie() {
		ResponseCookie cookie = new SessionCookie(new AuthProperties(PASSWORD)).create(false);
		return new Cookie(cookie.getName(), cookie.getValue());
	}

}
