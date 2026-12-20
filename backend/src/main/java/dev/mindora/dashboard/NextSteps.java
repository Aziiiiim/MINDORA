package dev.mindora.dashboard;

import java.util.Set;

import dev.mindora.catalog.PathCatalog.ModuleOverview;
import dev.mindora.catalog.PathCatalog.PathOverview;
import dev.mindora.catalog.PathCatalog.StepKind;
import dev.mindora.catalog.PathCatalog.StepOverview;

/**
 * Where the learner stands in a path. The next step is the first lesson or deck, in path order, that
 * is not marked as done: the learner decides when a step is done, including decks (whose cards keep
 * being reviewed afterwards).
 */
final class NextSteps {

	private NextSteps() {
	}

	static PathStanding standing(PathOverview path, Set<String> completedLessons, Set<String> completedDecks) {
		int total = 0;
		int done = 0;
		NextStep next = null;
		for (ModuleOverview module : path.modules()) {
			for (StepOverview step : module.steps()) {
				total++;
				boolean isDone = (step.kind() == StepKind.LESSON) ? completedLessons.contains(step.id())
						: completedDecks.contains(step.id());
				if (isDone) {
					done++;
				}
				else if (next == null) {
					next = new NextStep(step.kind(), step.id(), step.title(), module.title());
				}
			}
		}
		return new PathStanding(path, done, total, next);
	}

	/** @param next the first step not done, or null when the whole path is done */
	record PathStanding(PathOverview path, int doneSteps, int totalSteps, NextStep next) {
	}

	record NextStep(StepKind kind, String id, String title, String moduleTitle) {
	}

}
