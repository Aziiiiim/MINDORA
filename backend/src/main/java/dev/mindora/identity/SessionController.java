package dev.mindora.identity;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.ErrorResponseException;

/** Opens Mindora with its single password (no user names, no accounts). */
@RestController
@RequestMapping(path = SessionController.PATH, produces = MediaType.APPLICATION_JSON_VALUE)
class SessionController {

	static final String PATH = "/api/session";

	/** Slows down guessing: one wrong password costs a second. */
	private static final Duration FAILURE_DELAY = Duration.ofSeconds(1);

	private final AuthProperties properties;

	private final SessionCookie cookie;

	SessionController(AuthProperties properties, SessionCookie cookie) {
		this.properties = properties;
		this.cookie = cookie;
	}

	@GetMapping
	SessionResponse get(HttpServletRequest request) {
		return new SessionResponse(cookie.isPresentIn(request));
	}

	@PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
	ResponseEntity<Void> open(@Valid @RequestBody PasswordRequest body, HttpServletRequest request)
			throws InterruptedException {
		boolean correct = MessageDigest.isEqual(properties.password().getBytes(StandardCharsets.UTF_8),
				body.password().getBytes(StandardCharsets.UTF_8));
		if (!correct) {
			Thread.sleep(FAILURE_DELAY);
			throw new ErrorResponseException(HttpStatus.UNAUTHORIZED,
					ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Wrong password."), null);
		}
		return ResponseEntity.noContent()
			.header(HttpHeaders.SET_COOKIE, cookie.create(request.isSecure()).toString())
			.build();
	}

	record PasswordRequest(@NotNull String password) {
	}

	record SessionResponse(boolean authenticated) {
	}

}
