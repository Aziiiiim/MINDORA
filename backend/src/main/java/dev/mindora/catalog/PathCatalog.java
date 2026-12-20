package dev.mindora.catalog;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.mindora.catalog.LearningDomainService.PathDetail;
import dev.mindora.catalog.LearningDomainService.StepType;

/** Learning paths as other modules see them: the active ones, with their steps in order. */
@Service
@Transactional(readOnly = true)
public class PathCatalog {

	private final LearningDomainService domains;

	PathCatalog(LearningDomainService domains) {
		this.domains = domains;
	}

	/** Every active path, domain by domain (sorted by name), with its modules and steps in path order. */
	public List<PathOverview> activePaths() {
		List<PathOverview> result = new ArrayList<>();
		for (LearningDomain domain : domains.findAll()) {
			for (PathDetail path : domains.getDetail(domain.getSlug()).paths()) {
				List<ModuleOverview> modules = path.modules()
					.stream()
					.map(module -> new ModuleOverview(module.id(), module.title(),
							module.steps()
								.stream()
								.map(step -> new StepOverview(
										step.type() == StepType.LESSON ? StepKind.LESSON : StepKind.DECK, step.id(),
										step.title()))
								.toList()))
					.toList();
				result.add(new PathOverview(domain.getSlug(), domain.getName(), path.id(), path.title(), modules));
			}
		}
		return result;
	}

	public record PathOverview(String domainSlug, String domainName, String id, String title,
			List<ModuleOverview> modules) {
	}

	public record ModuleOverview(String id, String title, List<StepOverview> steps) {
	}

	/** @param id the lesson's or deck's id from the content files */
	public record StepOverview(StepKind kind, String id, String title) {
	}

	public enum StepKind {

		LESSON, DECK

	}

}
