package dev.mindora.notes;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import dev.mindora.notes.NoteService.NoteView;

@RestController
@RequestMapping(path = "/api/notes", produces = MediaType.APPLICATION_JSON_VALUE)
class NoteController {

	static final int MAX_LENGTH = 20_000;

	private final NoteService service;

	NoteController(NoteService service) {
		this.service = service;
	}

	/**
	 * Every note, a domain's notes (its lessons' included) with {@code domain}, or a lesson's with
	 * {@code domain} and {@code lesson}. Most recently changed first.
	 */
	@GetMapping
	List<NoteResponse> list(@RequestParam(required = false) String domain,
			@RequestParam(required = false) String lesson) {
		if (lesson != null && domain == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"A lesson is looked up within its domain: give 'domain' too.");
		}
		return service.list(domain, lesson).stream().map(NoteResponse::from).toList();
	}

	@PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	NoteResponse create(@Valid @RequestBody CreateNoteRequest request) {
		return NoteResponse.from(service.create(request.domainSlug(), request.lessonId(), request.body()));
	}

	@PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
	NoteResponse edit(@PathVariable UUID id, @Valid @RequestBody EditNoteRequest request) {
		return NoteResponse.from(service.edit(id, request.body()));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable UUID id) {
		service.delete(id);
	}

	/** @param lessonId the lesson's id from the content files, or null for a note on the domain */
	record CreateNoteRequest(@NotBlank String domainSlug, @Schema(types = { "string", "null" }) String lessonId,
			@NotBlank @Size(max = MAX_LENGTH) String body) {
	}

	record EditNoteRequest(@NotBlank @Size(max = MAX_LENGTH) String body) {
	}

	/** {@code body} is plain text, line breaks kept. {@code lessonId} and {@code lessonTitle} are null for a domain note. */
	record NoteResponse(UUID id, String body, String domainSlug, String domainName,
			@Schema(types = { "string", "null" }) String lessonId,
			@Schema(types = { "string", "null" }) String lessonTitle, Instant createdAt, Instant updatedAt) {

		static NoteResponse from(NoteView note) {
			return new NoteResponse(note.id(), note.body(), note.domain().slug(), note.domain().name(),
					(note.lesson() != null) ? note.lesson().externalId() : null,
					(note.lesson() != null) ? note.lesson().title() : null, note.createdAt(), note.updatedAt());
		}

	}

}
