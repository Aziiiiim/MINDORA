package dev.mindora.dashboard;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import io.swagger.v3.oas.annotations.media.Schema;

import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.mindora.activity.ActivityLog;
import dev.mindora.activity.ActivityLog.DayActivity;
import dev.mindora.catalog.PathCatalog;
import dev.mindora.catalog.PathCatalog.PathOverview;
import dev.mindora.catalog.PathCatalog.StepKind;
import dev.mindora.dashboard.NextSteps.NextStep;
import dev.mindora.dashboard.NextSteps.PathStanding;
import dev.mindora.progress.ProgressService;
import dev.mindora.review.ReviewQueue;
import dev.mindora.review.ReviewQueue.Waiting;

/**
 * The screen that opens every day, in a single request: what is waiting in review, where each
 * learning path stands, and what was done today. Read-only: it only composes the other modules.
 */
@RestController
@RequestMapping(path = "/api/today", produces = MediaType.APPLICATION_JSON_VALUE)
class TodayController {

	private final ReviewQueue reviewQueue;

	private final PathCatalog paths;

	private final ProgressService progress;

	private final ActivityLog activity;

	TodayController(ReviewQueue reviewQueue, PathCatalog paths, ProgressService progress, ActivityLog activity) {
		this.reviewQueue = reviewQueue;
		this.paths = paths;
		this.progress = progress;
		this.activity = activity;
	}

	/** One transaction, so that the parts of the screen agree with each other. */
	@GetMapping
	@Transactional(readOnly = true)
	TodayResponse today() {
		List<PathOverview> activePaths = paths.activePaths();
		Set<String> slugs = activePaths.stream().map(PathOverview::domainSlug).collect(Collectors.toSet());
		Map<String, Set<String>> lessonsDone = slugs.stream()
			.collect(Collectors.toMap(Function.identity(), slug -> new HashSet<>(progress.completedLessons(slug))));
		Map<String, Set<String>> decksDone = slugs.stream()
			.collect(Collectors.toMap(Function.identity(), slug -> new HashSet<>(progress.completedDecks(slug))));

		List<PathResponse> pathResponses = activePaths.stream()
			.map(path -> NextSteps.standing(path, lessonsDone.get(path.domainSlug()), decksDone.get(path.domainSlug())))
			.map(PathResponse::from)
			.toList();
		return new TodayResponse(ReviewResponse.from(reviewQueue.waiting()), pathResponses,
				ActivityResponse.from(activity.today()));
	}

	record TodayResponse(ReviewResponse review, List<PathResponse> paths, ActivityResponse activity) {
	}

	/**
	 * @param hasCardNow whether opening the review now shows a card
	 * @param nextDueAt when the next card is due, when there is nothing to review now
	 */
	record ReviewResponse(int dueCount, int newCount, boolean hasCardNow,
			@Schema(types = { "string", "null" }, format = "date-time") Instant nextDueAt) {

		static ReviewResponse from(Waiting waiting) {
			return new ReviewResponse(waiting.dueCount(), waiting.newCount(), waiting.hasCardNow(),
					waiting.nextDueAt());
		}

	}

	/** @param next the first step not done yet, or null when the whole path is done */
	record PathResponse(String domainSlug, String domainName, String id, String title, int doneSteps, int totalSteps,
			@Schema(types = { "object", "null" }) NextStepResponse next) {

		static PathResponse from(PathStanding standing) {
			PathOverview path = standing.path();
			return new PathResponse(path.domainSlug(), path.domainName(), path.id(), path.title(), standing.doneSteps(),
					standing.totalSteps(), (standing.next() != null) ? NextStepResponse.from(standing.next()) : null);
		}

	}

	record NextStepResponse(StepKind type, String id, String title, String moduleTitle) {

		static NextStepResponse from(NextStep step) {
			return new NextStepResponse(step.kind(), step.id(), step.title(), step.moduleTitle());
		}

	}

	/**
	 * @param practised cards answered in free practice, outside their schedule
	 * @param reviewSeconds time spent answering cards today, review and practice
	 */
	record ActivityResponse(int reviews, int practised, long reviewSeconds, int lessonsCompleted,
			int decksCompleted) {

		static ActivityResponse from(DayActivity day) {
			return new ActivityResponse(day.reviews(), day.practised(), day.reviewTime().toSeconds(),
					day.lessonsCompleted(), day.decksCompleted());
		}

	}

}
