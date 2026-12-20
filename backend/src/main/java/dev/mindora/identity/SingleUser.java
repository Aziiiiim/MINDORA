package dev.mindora.identity;

import java.time.ZoneId;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Mindora has a single user and no authentication yet (ADR 0006): every request acts for the user
 * created by the database migration.
 */
@Component
class SingleUser implements CurrentUser {

	/** Created by {@code V3__create_app_user_and_lesson_progress.sql}. */
	static final UUID OWNER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

	private final ZoneId zone;

	/** @param timeZone the {@code mindora.time-zone} setting; the server's time zone when it is not set */
	SingleUser(@Value("${mindora.time-zone:}") String timeZone) {
		this.zone = timeZone.isBlank() ? ZoneId.systemDefault() : ZoneId.of(timeZone);
	}

	@Override
	public UUID id() {
		return OWNER_ID;
	}

	@Override
	public ZoneId zone() {
		return zone;
	}

}
