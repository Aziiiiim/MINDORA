package dev.mindora.catalog;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.mindora.catalog.LearningDomainService.DomainDetail;
import dev.mindora.catalog.LearningDomainService.ModuleDetail;
import dev.mindora.catalog.LearningDomainService.PathDetail;
import dev.mindora.catalog.LearningDomainService.StepDetail;
import dev.mindora.catalog.LearningDomainService.StepType;

/**
 * Read-only: domains and their paths come from the content repository (ADR 0004). Content ids from
 * the files (e.g. {@code m1-core}) are exposed rather than database ids, so URLs stay readable.
 */
@RestController
@RequestMapping(path = "/api/domains", produces = MediaType.APPLICATION_JSON_VALUE)
class LearningDomainController {

	private final LearningDomainService service;

	private final LessonCatalog lessons;

	LearningDomainController(LearningDomainService service, LessonCatalog lessons) {
		this.service = service;
		this.lessons = lessons;
	}

	@GetMapping
	List<LearningDomainResponse> list() {
		return service.findAll().stream().map(LearningDomainResponse::from).toList();
	}

	@GetMapping("/{slug}")
	LearningDomainDetailResponse get(@PathVariable String slug) {
		return LearningDomainDetailResponse.from(service.getDetail(slug));
	}

	@GetMapping("/{slug}/lessons/{lessonId}")
	LessonResponse getLesson(@PathVariable String slug, @PathVariable String lessonId) {
		return LessonResponse.from(lessons.read(slug, lessonId));
	}

	/** A lesson and the domain it belongs to; {@code body} is Markdown. */
	record LessonResponse(String id, String title, String body, String domainSlug, String domainName) {

		static LessonResponse from(LessonCatalog.LessonView view) {
			return new LessonResponse(view.lesson().getExternalId(), view.lesson().getTitle(), view.lesson().getBody(),
					view.domain().getSlug(), view.domain().getName());
		}

	}

	record LearningDomainResponse(String slug, String name,
			@Schema(types = { "string", "null" }) String description) {

		static LearningDomainResponse from(LearningDomain domain) {
			return new LearningDomainResponse(domain.getSlug(), domain.getName(), domain.getDescription());
		}

	}

	/** A domain may have no path yet; a list keeps room for several paths later. */
	record LearningDomainDetailResponse(String slug, String name,
			@Schema(types = { "string", "null" }) String description, List<LearningPathResponse> paths) {

		static LearningDomainDetailResponse from(DomainDetail detail) {
			LearningDomain domain = detail.domain();
			return new LearningDomainDetailResponse(domain.getSlug(), domain.getName(), domain.getDescription(),
					detail.paths().stream().map(LearningPathResponse::from).toList());
		}

	}

	record LearningPathResponse(String id, String title, @Schema(types = { "string", "null" }) String description,
			List<PathModuleResponse> modules) {

		static LearningPathResponse from(PathDetail path) {
			return new LearningPathResponse(path.id(), path.title(), path.description(),
					path.modules().stream().map(PathModuleResponse::from).toList());
		}

	}

	record PathModuleResponse(String id, String title, List<PathStepResponse> steps) {

		static PathModuleResponse from(ModuleDetail module) {
			return new PathModuleResponse(module.id(), module.title(),
					module.steps().stream().map(PathStepResponse::from).toList());
		}

	}

	/** A lesson or a deck; {@code cardCount} is null for lessons. */
	record PathStepResponse(StepType type, String id, String title,
			@Schema(types = { "integer", "null" }) Integer cardCount) {

		static PathStepResponse from(StepDetail step) {
			return new PathStepResponse(step.type(), step.id(), step.title(), step.cardCount());
		}

	}

}
