package dev.mindora.catalog;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.ErrorResponseException;

@Service
@Transactional(readOnly = true)
class LearningDomainService {

	private final LearningDomainRepository repository;

	private final Clock clock;

	LearningDomainService(LearningDomainRepository repository, Clock clock) {
		this.repository = repository;
		this.clock = clock;
	}

	List<LearningDomain> findAll() {
		return repository.findAllByOrderByNameAsc();
	}

	LearningDomain getBySlug(String slug) {
		return repository.findBySlug(slug)
			.orElseThrow(() -> problem(HttpStatus.NOT_FOUND, "No learning domain with slug '%s'.".formatted(slug)));
	}

	/**
	 * Creates a domain whose slug is derived from its name.
	 * <p>
	 * The uniqueness check gives a clear error in the normal case. Two concurrent requests could
	 * still pass it; the database unique constraint then rejects the second one, which is acceptable
	 * for a single-user application.
	 */
	@Transactional
	LearningDomain create(String name, String description) {
		String trimmedName = name.strip();
		String slug = Slugs.from(trimmedName);
		if (slug.isEmpty()) {
			throw problem(HttpStatus.BAD_REQUEST, "The name must contain at least one Latin letter or digit.");
		}
		if (repository.existsBySlug(slug)) {
			throw problem(HttpStatus.CONFLICT, "A learning domain with slug '%s' already exists.".formatted(slug));
		}
		return repository.save(new LearningDomain(slug, trimmedName, blankToNull(description), now()));
	}

	/** PostgreSQL stores timestamps with microsecond precision: truncate so the returned value matches the stored one. */
	private Instant now() {
		return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}

	private static ErrorResponseException problem(HttpStatus status, String detail) {
		return new ErrorResponseException(status, ProblemDetail.forStatusAndDetail(status, detail), null);
	}

}
