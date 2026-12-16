package dev.mindora.progress;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The user's progress in a domain. Kept apart from the domain's description (served by the catalog)
 * so that the catalog never depends on progress.
 */
@RestController
@RequestMapping(path = "/api/domains/{slug}", produces = MediaType.APPLICATION_JSON_VALUE)
class LessonProgressController {

	private final LessonProgressService service;

	LessonProgressController(LessonProgressService service) {
		this.service = service;
	}

	@GetMapping("/progress")
	DomainProgressResponse get(@PathVariable String slug) {
		return new DomainProgressResponse(service.completedLessons(slug));
	}

	/** Idempotent: marking a lesson that is already done changes nothing. */
	@PutMapping("/lessons/{lessonId}/completion")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void markDone(@PathVariable String slug, @PathVariable String lessonId) {
		service.markDone(slug, lessonId);
	}

	@DeleteMapping("/lessons/{lessonId}/completion")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void markNotDone(@PathVariable String slug, @PathVariable String lessonId) {
		service.markNotDone(slug, lessonId);
	}

	/** Ids, from the content files, of the lessons marked as done. */
	record DomainProgressResponse(List<String> completedLessons) {
	}

}
