package dev.mindora.catalog;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/domains", produces = MediaType.APPLICATION_JSON_VALUE)
class LearningDomainController {

	private final LearningDomainService service;

	LearningDomainController(LearningDomainService service) {
		this.service = service;
	}

	@GetMapping
	List<LearningDomainResponse> list() {
		return service.findAll().stream().map(LearningDomainResponse::from).toList();
	}

	@GetMapping("/{slug}")
	LearningDomainResponse get(@PathVariable String slug) {
		return LearningDomainResponse.from(service.getBySlug(slug));
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED) // Documents the status in OpenAPI; the ResponseEntity sets it at runtime.
	ResponseEntity<LearningDomainResponse> create(@Valid @RequestBody CreateLearningDomainRequest request) {
		LearningDomain created = service.create(request.name(), request.description());
		return ResponseEntity.created(URI.create("/api/domains/" + created.getSlug()))
			.body(LearningDomainResponse.from(created));
	}

	record CreateLearningDomainRequest(@NotBlank @Size(max = 100) String name, @Size(max = 1000) String description) {
	}

	/** Every property is always present in the JSON; only {@code description} may be null. */
	record LearningDomainResponse(@Schema(requiredMode = RequiredMode.REQUIRED) UUID id,
			@Schema(requiredMode = RequiredMode.REQUIRED) String slug,
			@Schema(requiredMode = RequiredMode.REQUIRED) String name,
			@Schema(requiredMode = RequiredMode.REQUIRED, types = { "string", "null" }) String description,
			@Schema(requiredMode = RequiredMode.REQUIRED) Instant createdAt) {

		static LearningDomainResponse from(LearningDomain domain) {
			return new LearningDomainResponse(domain.getId(), domain.getSlug(), domain.getName(),
					domain.getDescription(), domain.getCreatedAt());
		}

	}

}
