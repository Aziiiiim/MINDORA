package dev.mindora.catalog;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import dev.mindora.catalog.CaptureService.CapturedCard;

/** Quick capture: cards added in the app, outside the content files (ADR 0007). */
@RestController
@RequestMapping(path = "/api/captures", produces = MediaType.APPLICATION_JSON_VALUE)
class CaptureController {

	private final CaptureService service;

	CaptureController(CaptureService service) {
		this.service = service;
	}

	@PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	CapturedCardResponse capture(@Valid @RequestBody CaptureRequest request) {
		return CapturedCardResponse.from(service.capture(request.domainSlug(), request.front().strip(),
				request.back().strip(), blankToNull(request.note())));
	}

	/** The 50 latest captured cards, newest first. */
	@GetMapping
	List<CapturedCardResponse> recent() {
		return service.recent().stream().map(CapturedCardResponse::from).toList();
	}

	@PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
	CapturedCardResponse edit(@PathVariable UUID id, @Valid @RequestBody CardTextRequest request) {
		return CapturedCardResponse
			.from(service.edit(id, request.front().strip(), request.back().strip(), blankToNull(request.note())));
	}

	/** Removes the card from review; its history is kept. Idempotent. */
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void remove(@PathVariable UUID id) {
		service.remove(id);
	}

	private static String blankToNull(String text) {
		return (text == null || text.isBlank()) ? null : text.strip();
	}

	/** @param note an optional hint shown with the answer */
	record CaptureRequest(@NotBlank String domainSlug, @NotBlank @Size(max = 500) String front,
			@NotBlank @Size(max = 500) String back,
			@Size(max = 1000) @Schema(types = { "string", "null" }) String note) {
	}

	record CardTextRequest(@NotBlank @Size(max = 500) String front, @NotBlank @Size(max = 500) String back,
			@Size(max = 1000) @Schema(types = { "string", "null" }) String note) {
	}

	record CapturedCardResponse(UUID id, String front, String back, @Schema(types = { "string", "null" }) String note,
			String domainSlug, String domainName, Instant capturedAt) {

		static CapturedCardResponse from(CapturedCard captured) {
			Card card = captured.card();
			return new CapturedCardResponse(card.getId(), card.getFront(), card.getBack(), card.getNote(),
					captured.domain().getSlug(), captured.domain().getName(), card.getCapturedAt());
		}

	}

}
