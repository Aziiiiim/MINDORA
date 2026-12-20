package dev.mindora.activity;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.mindora.identity.CurrentUser;

/** What the learner has done, as other modules see it. */
@Service
@Transactional(readOnly = true)
public class ActivityLog {

	private final ActivityEventRepository events;

	private final CurrentUser currentUser;

	private final Clock clock;

	ActivityLog(ActivityEventRepository events, CurrentUser currentUser, Clock clock) {
		this.events = events;
		this.currentUser = currentUser;
		this.clock = clock;
	}

	/** The current user's activity since the start of their day, in their time zone. */
	public DayActivity today() {
		ZoneId zone = currentUser.zone();
		Instant now = clock.instant();
		Instant startOfToday = LocalDate.ofInstant(now, zone).atStartOfDay(zone).toInstant();

		Map<ActivityType, TypeTotal> totals = new EnumMap<>(ActivityType.class);
		for (TypeTotal total : events.totalsByType(currentUser.id(), startOfToday, now)) {
			totals.put(total.type(), total);
		}
		return new DayActivity(count(totals, ActivityType.CARD_REVIEWED), count(totals, ActivityType.CARD_PRACTISED),
				duration(totals, ActivityType.CARD_REVIEWED).plus(duration(totals, ActivityType.CARD_PRACTISED)),
				count(totals, ActivityType.LESSON_COMPLETED), count(totals, ActivityType.DECK_COMPLETED));
	}

	private static Duration duration(Map<ActivityType, TypeTotal> totals, ActivityType type) {
		TypeTotal total = totals.get(type);
		return Duration.ofMillis((total != null) ? total.durationMs() : 0);
	}

	private static int count(Map<ActivityType, TypeTotal> totals, ActivityType type) {
		TypeTotal total = totals.get(type);
		return (total != null) ? total.count().intValue() : 0;
	}

	/**
	 * @param reviews cards answered in review, on schedule
	 * @param practised cards answered in free practice, off schedule
	 * @param reviewTime time spent answering cards, review and practice, from the durations the app measured
	 */
	public record DayActivity(int reviews, int practised, Duration reviewTime, int lessonsCompleted,
			int decksCompleted) {
	}

}
