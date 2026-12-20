package dev.mindora.dashboard;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import dev.mindora.catalog.PathCatalog.ModuleOverview;
import dev.mindora.catalog.PathCatalog.PathOverview;
import dev.mindora.catalog.PathCatalog.StepKind;
import dev.mindora.catalog.PathCatalog.StepOverview;
import dev.mindora.dashboard.NextSteps.NextStep;
import dev.mindora.dashboard.NextSteps.PathStanding;

class NextStepsTests {

	private static final PathOverview PATH = new PathOverview("bahasa", "Bahasa", "spoken", "Spoken",
			List.of(new ModuleOverview("m1", "First sentences",
					List.of(new StepOverview(StepKind.LESSON, "pronouns", "Pronouns"),
							new StepOverview(StepKind.DECK, "core", "Core"))),
					new ModuleOverview("m2", "Questions",
							List.of(new StepOverview(StepKind.LESSON, "questions", "Asking")))));

	@Test
	void startsWithTheFirstStep() {
		PathStanding standing = NextSteps.standing(PATH, Set.of(), Set.of());

		assertThat(standing.next()).isEqualTo(new NextStep(StepKind.LESSON, "pronouns", "Pronouns", "First sentences"));
		assertThat(standing.doneSteps()).isZero();
		assertThat(standing.totalSteps()).isEqualTo(3);
	}

	@Test
	void waitsForTheDeckToBeMarkedAsDone() {
		PathStanding standing = NextSteps.standing(PATH, Set.of("pronouns", "questions"), Set.of());

		assertThat(standing.next()).isEqualTo(new NextStep(StepKind.DECK, "core", "Core", "First sentences"));
		assertThat(standing.doneSteps()).isEqualTo(2);
	}

	@Test
	void movesToTheNextModule() {
		PathStanding standing = NextSteps.standing(PATH, Set.of("pronouns"), Set.of("core"));

		assertThat(standing.next()).isEqualTo(new NextStep(StepKind.LESSON, "questions", "Asking", "Questions"));
	}

	@Test
	void doesNotConfuseALessonAndADeckWithTheSameId() {
		PathStanding standing = NextSteps.standing(PATH, Set.of("pronouns", "core"), Set.of());

		assertThat(standing.next().id()).isEqualTo("core");
	}

	@Test
	void hasNoNextStepOnceEverythingIsDone() {
		PathStanding standing = NextSteps.standing(PATH, Set.of("pronouns", "questions"), Set.of("core"));

		assertThat(standing.next()).isNull();
		assertThat(standing.doneSteps()).isEqualTo(3);
	}

}
