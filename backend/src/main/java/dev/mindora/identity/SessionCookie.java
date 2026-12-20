package dev.mindora.identity;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * The cookie that proves the password was given. Its value is an HMAC of a fixed message keyed by the
 * password: it survives restarts and redeployments, and changing the password signs everyone out.
 * HttpOnly, so scripts cannot read it, and SameSite=Lax, so other sites cannot send it with their
 * requests (which also protects the API against CSRF).
 */
@Component
class SessionCookie {

	static final String NAME = "mindora_session";

	private static final Duration LIFETIME = Duration.ofDays(365);

	private final byte[] expected;

	SessionCookie(AuthProperties properties) {
		this.expected = sign(properties.password());
	}

	boolean isPresentIn(HttpServletRequest request) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return false;
		}
		return Arrays.stream(cookies)
			.filter(cookie -> NAME.equals(cookie.getName()))
			.anyMatch(cookie -> MessageDigest.isEqual(expected, cookie.getValue().getBytes(StandardCharsets.UTF_8)));
	}

	/** Secure (HTTPS only) when the request came over HTTPS, so that it also works on localhost. */
	ResponseCookie create(boolean secure) {
		return ResponseCookie.from(NAME, new String(expected, StandardCharsets.UTF_8))
			.httpOnly(true)
			.secure(secure)
			.sameSite("Lax")
			.path("/")
			.maxAge(LIFETIME)
			.build();
	}

	private static byte[] sign(String password) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(password.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			byte[] signature = mac.doFinal("mindora-session-v1".getBytes(StandardCharsets.UTF_8));
			return Base64.getUrlEncoder().withoutPadding().encodeToString(signature).getBytes(StandardCharsets.UTF_8);
		}
		catch (GeneralSecurityException ex) {
			throw new IllegalStateException("HMAC-SHA256 is not available", ex);
		}
	}

}
